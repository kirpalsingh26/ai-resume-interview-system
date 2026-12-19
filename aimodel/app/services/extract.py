from __future__ import annotations

import io
import re
from decimal import Decimal, InvalidOperation
from pathlib import Path

import pandas as pd
from pypdf import PdfReader

from app.core.config import settings
from app.schemas.estimate import CanonicalEstimate, EstimateItem, ExtractResponse, FieldEvidence, ModelMeta, Party


MONEY = re.compile(r"(?:₹|rs\.?\s*)?([0-9]{1,3}(?:,[0-9]{2,3})+|[0-9]+)(?:\.[0-9]{1,2})?", re.I)
QTY = re.compile(r"^\s*(\d+(?:\.\d+)?)\s+([a-zA-Z%]{0,12})\s+(.*)$")


def _dec(value: str | float | int | None) -> Decimal | None:
    if value is None or value == "":
        return None
    try:
        return Decimal(str(value).replace(",", "").replace("₹", "").strip())
    except (InvalidOperation, ValueError):
        return None


def _meta() -> ModelMeta:
    return ModelMeta(model_name="estimate-extractor", model_version=settings.model_version)


def extract_bytes(filename: str, content: bytes, content_type: str) -> ExtractResponse:
    suffix = Path(filename).suffix.lower()
    raw = ""
    estimate = CanonicalEstimate()
    warnings: list[str] = []

    try:
        if suffix in {".xlsx", ".xls", ".csv"}:
            raw, estimate = _from_tabular(filename, content, suffix)
        elif suffix == ".pdf":
            raw, estimate = _from_pdf(content)
        elif suffix == ".docx":
            raw, estimate = _from_docx(content)
        elif suffix in {".jpg", ".jpeg", ".png"}:
            raw = ""
            warnings.append("OCR is not configured for image files. Please enter line items or upload PDF/Excel.")
            estimate.overall_confidence = 0.2
            estimate.evidence.append(
                FieldEvidence(field="document", value=None, confidence=0.2, source="image", provenance="REQUIRES_VERIFICATION")
            )
        else:
            raw = content.decode("utf-8", errors="ignore")
            estimate = _from_text(raw)
    except Exception as exc:  # noqa: BLE001
        warnings.append(f"Parser warning: {exc}")
        estimate = _from_text(content.decode("utf-8", errors="ignore"))

    estimate.warnings.extend(warnings)
    if estimate.grand_total is None:
        estimate.warnings.append("WARNING: Please verify this information. Grand total was not confirmed.")
    if not estimate.items:
        estimate.warnings.append("WARNING: Please verify this information. No line items were extracted with high confidence.")
        estimate.overall_confidence = min(estimate.overall_confidence, 0.35)
    return ExtractResponse(estimate=estimate, raw_text=raw[:20000], meta=_meta())


def _from_tabular(filename: str, content: bytes, suffix: str) -> tuple[str, CanonicalEstimate]:
    buffer = io.BytesIO(content)
    if suffix == ".csv":
        frame = pd.read_csv(buffer)
    else:
        engine = "xlrd" if suffix == ".xls" else "openpyxl"
        try:
            frame = pd.read_excel(buffer, engine=engine)
        except Exception:
            buffer.seek(0)
            frame = pd.read_excel(buffer)
    frame = frame.dropna(how="all")
    columns = {str(c).strip().lower(): c for c in frame.columns}
    name_col = _first(columns, ["product", "item", "name", "description", "particulars"])
    qty_col = _first(columns, ["qty", "quantity", "qty."])
    price_col = _first(columns, ["rate", "unit price", "price", "unit_price"])
    total_col = _first(columns, ["amount", "total", "line total", "value"])
    items: list[EstimateItem] = []
    for _, row in frame.iterrows():
        name = str(row.get(name_col, "")).strip() if name_col else ""
        if not name or name.lower() in {"nan", "none"}:
            continue
        qty = _dec(row.get(qty_col)) if qty_col else Decimal("1")
        price = _dec(row.get(price_col)) if price_col else None
        total = _dec(row.get(total_col)) if total_col else None
        items.append(
            EstimateItem(
                name=name,
                original_name=name,
                normalized_name=_normalize_name(name),
                quantity=qty or Decimal("1"),
                unit_price=price,
                total=total,
                confidence=0.82 if price or total else 0.55,
            )
        )
    estimate = CanonicalEstimate(items=items, overall_confidence=0.8 if items else 0.3)
    totals = [i.total for i in items if i.total is not None]
    if totals:
        estimate.subtotal = sum(totals, Decimal("0"))
        estimate.grand_total = estimate.subtotal
        estimate.evidence.append(
            FieldEvidence(field="grand_total", value=str(estimate.grand_total), confidence=0.7, source="spreadsheet", provenance="ESTIMATED")
        )
    raw = frame.head(50).to_csv(index=False)
    return raw, estimate


def _from_pdf(content: bytes) -> tuple[str, CanonicalEstimate]:
    reader = PdfReader(io.BytesIO(content))
    pages = []
    for index, page in enumerate(reader.pages):
        text = page.extract_text() or ""
        pages.append(f"[page {index + 1}]\n{text}")
    raw = "\n".join(pages)
    estimate = _from_text(raw)
    return raw, estimate


def _from_docx(content: bytes) -> tuple[str, CanonicalEstimate]:
    from docx import Document

    document = Document(io.BytesIO(content))
    parts = [p.text for p in document.paragraphs]
    for table in document.tables:
        for row in table.rows:
            parts.append(" | ".join(cell.text for cell in row.cells))
    raw = "\n".join(parts)
    return raw, _from_text(raw)


def _from_text(raw: str) -> CanonicalEstimate:
    estimate = CanonicalEstimate()
    lines = [line.strip() for line in raw.splitlines() if line.strip()]
    company = _capture(lines, r"(?:from|vendor|company|issued by)\s*[:\-]\s*(.+)", "company")
    if company:
        estimate.company = Party(name=company)
        estimate.evidence.append(FieldEvidence(field="company.name", value=company, confidence=0.7, original_text=company, provenance="CONFIRMED"))
    number = _capture(lines, r"(?:estimate|quotation|quote|invoice)\s*(?:no\.?|number|#)\s*[:\-]?\s*([A-Z0-9\-\/]+)", "number")
    if number:
        estimate.estimate_number = number
    warranty = _capture(lines, r"warranty\s*[:\-]?\s*(.+)", "warranty")
    if warranty:
        estimate.warranty = warranty
        estimate.evidence.append(FieldEvidence(field="warranty", value=warranty, confidence=0.75, original_text=warranty, provenance="CONFIRMED"))
    else:
        estimate.evidence.append(FieldEvidence(field="warranty", value=None, confidence=0.2, provenance="NOT_PROVIDED"))
        estimate.warnings.append("WARNING: Please verify this information. Warranty was not provided in estimate.")
    payment = _capture(lines, r"payment(?:\s+terms)?\s*[:\-]?\s*(.+)", "payment")
    if payment:
        estimate.payment_terms = payment
    delivery = _capture(lines, r"deliver(?:y|ed)\s*[:\-]?\s*(.+)", "delivery")
    if delivery:
        estimate.delivery = delivery
    total_line = _capture(lines, r"(?:grand\s*)?total\s*[:\-]?\s*(.+)", "total")
    if total_line:
        estimate.grand_total = _dec(total_line)
        estimate.evidence.append(
            FieldEvidence(field="grand_total", value=str(estimate.grand_total), confidence=0.8, original_text=total_line, provenance="CONFIRMED")
        )
    estimate.installation = _money_near(raw, ["installation", "setup charges", "labour installation"])
    estimate.transportation = _money_near(raw, ["transport", "freight", "delivery charges"])
    estimate.tax = _money_near(raw, ["gst", "tax", "igst", "cgst"])
    items: list[EstimateItem] = []
    for line in lines:
        item = _parse_item_line(line)
        if item:
            items.append(item)
    estimate.items = items[:80]
    estimate.overall_confidence = 0.72 if items and estimate.grand_total is not None else 0.48
    return estimate


def _parse_item_line(line: str) -> EstimateItem | None:
    if len(line) < 6 or line.lower().startswith(("page ", "total", "subtotal", "gst", "thank")):
        return None
    amounts = [_dec(m.group(0)) for m in MONEY.finditer(line)]
    amounts = [a for a in amounts if a is not None]
    match = QTY.match(line)
    if match and amounts:
        qty = _dec(match.group(1)) or Decimal("1")
        unit = match.group(2)
        name = match.group(3)
        name = MONEY.sub("", name).strip(" -|")
        total = amounts[-1]
        price = amounts[-2] if len(amounts) > 1 else None
        return EstimateItem(
            name=name or line,
            original_name=line,
            normalized_name=_normalize_name(name or line),
            quantity=qty,
            unit=unit,
            unit_price=price,
            total=total,
            confidence=0.7,
        )
    if amounts and any(token in line.lower() for token in ["ton", "ac", "cable", "pipe", "panel", "labour", "install", "unit"]):
        name = MONEY.sub("", line).strip(" -|")
        return EstimateItem(
            name=name,
            original_name=line,
            normalized_name=_normalize_name(name),
            unit_price=amounts[0] if len(amounts) == 1 else amounts[-2] if len(amounts) > 1 else None,
            total=amounts[-1],
            confidence=0.58,
        )
    return None


def _capture(lines: list[str], pattern: str, _name: str) -> str:
    compiled = re.compile(pattern, re.I)
    for line in lines:
        match = compiled.search(line)
        if match:
            return match.group(1).strip()
    return ""


def _money_near(text: str, keywords: list[str]) -> Decimal | None:
    lower = text.lower()
    for keyword in keywords:
        idx = lower.find(keyword)
        if idx >= 0:
            window = text[idx : idx + 80]
            match = MONEY.search(window)
            if match:
                return _dec(match.group(0))
    return None


def _first(columns: dict[str, object], candidates: list[str]):
    for candidate in candidates:
        if candidate in columns:
            return columns[candidate]
        for key, original in columns.items():
            if candidate in key:
                return original
    return None


def _normalize_name(name: str) -> str:
    value = name.lower()
    replacements = {
        "air conditioner": "ac",
        "a/c": "ac",
        "split ac": "split ac",
        "installation charges": "installation",
        "installation cost": "installation",
        "setup charges": "installation",
        "labour installation": "installation",
        "1.5t": "1.5 ton",
        "1.5 t": "1.5 ton",
        "5-star": "5 star",
        "5star": "5 star",
    }
    for src, dst in replacements.items():
        value = value.replace(src, dst)
    return re.sub(r"\s+", " ", value).strip()

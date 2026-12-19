FROM python:3.11-slim
WORKDIR /app
ENV PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1
COPY pyproject.toml .
COPY app app
COPY training training
RUN pip install --no-cache-dir .
RUN useradd --system --uid 1001 estimateai && chown -R estimateai:estimateai /app
USER estimateai
EXPOSE 8081
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8081"]

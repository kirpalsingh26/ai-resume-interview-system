# Training

Training is not enabled in Phase 1.

The intended pipeline is:

Raw Excel → clean → normalize → deduplicate → validate → label → company-aware split → LoRA/QLoRA → evaluate → MLflow registry → production adapter.

Never train by dumping raw Excel into a foundation model. Never overwrite production artifacts; register a new version.

from app.core.config import Settings


def test_settings_have_model_version() -> None:
    settings = Settings()
    assert settings.model_version

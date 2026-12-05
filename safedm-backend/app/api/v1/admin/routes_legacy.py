"""Compatibility shim for the pre-modular admin router import path."""

from app.api.v1.admin import router

__all__ = ["router"]

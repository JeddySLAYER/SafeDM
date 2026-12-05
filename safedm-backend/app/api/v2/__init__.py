"""Compatibility API V2.

V2 initially mirrors V1 intentionally: clients can migrate the base URL first,
while the server-side route split and response contracts evolve independently.
"""

from app.api.v1 import api_router

__all__ = ["api_router"]

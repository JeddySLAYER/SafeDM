"""Propose des brouillons de bulletins (CISA KEV) ; un admin les relit et les publie.

    python scripts/draft_bulletins.py --days 14
"""

import argparse
import json
import sys
import urllib.request
from datetime import date, timedelta
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from app.core.database import SessionLocal  # noqa: E402
from app.services.bulletin_drafts import KEV_URL, kev_drafts  # noqa: E402
from app.services.bulletin_service import BulletinService  # noqa: E402


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--days", type=int, default=14, help="Failles ajoutées à KEV depuis N jours")
    parser.add_argument("--file", help="Catalogue KEV local (sinon téléchargé)")
    args = parser.parse_args()
    if args.file:
        catalog = json.loads(Path(args.file).read_text(encoding="utf-8"))
    else:
        request = urllib.request.Request(KEV_URL, headers={"User-Agent": "SafeDM-bulletins"})
        with urllib.request.urlopen(request, timeout=30) as response:
            catalog = json.load(response)
    created = 0
    with SessionLocal() as db:
        service = BulletinService(db)
        for cve, draft in kev_drafts(catalog, date.today() - timedelta(days=args.days)):
            if cve and service.exists_external(cve):
                continue
            service.create(draft, author_id=None, external_id=cve or None)
            created += 1
    print(f"{created} brouillon(s) créé(s). À relire et publier dans le dashboard.")


if __name__ == "__main__":
    main()

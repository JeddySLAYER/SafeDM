"""Category on threats, for aggregated community trends."""

from alembic import op
import sqlalchemy as sa

revision = "0012_threat_category"
down_revision = "0011_bulletins"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column("threats", sa.Column("category", sa.String(32), nullable=True))
    op.create_index("ix_threats_category", "threats", ["category"])


def downgrade() -> None:
    op.drop_index("ix_threats_category", table_name="threats")
    op.drop_column("threats", "category")

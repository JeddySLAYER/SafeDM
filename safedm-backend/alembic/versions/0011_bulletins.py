"""Security news bulletins (drafted, reviewed, published)."""

from alembic import op
import sqlalchemy as sa

revision = "0011_bulletins"
down_revision = "0010_ml_model_artifacts"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "bulletins",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("title", sa.String(120), nullable=False),
        sa.Column("body", sa.Text(), nullable=False),
        sa.Column("level", sa.String(16), nullable=False, server_default="info"),
        sa.Column("category", sa.String(32), nullable=True),
        sa.Column("action", sa.String(160), nullable=True),
        sa.Column("source_name", sa.String(80), nullable=True),
        sa.Column("source_url", sa.String(512), nullable=True),
        sa.Column("external_id", sa.String(64), nullable=True, unique=True),
        sa.Column("status", sa.String(16), nullable=False, server_default="draft"),
        sa.Column("published_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("expires_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("created_by_user_id", sa.Integer(), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
    )
    op.create_index("ix_bulletins_status", "bulletins", ["status"])
    op.create_index("ix_bulletins_published_at", "bulletins", ["published_at"])


def downgrade() -> None:
    op.drop_index("ix_bulletins_published_at", table_name="bulletins")
    op.drop_index("ix_bulletins_status", table_name="bulletins")
    op.drop_table("bulletins")

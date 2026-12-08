"""Assemble the baseline from owned module SQL. Run with Python 3, no dependencies."""
from pathlib import Path

SQL = Path(__file__).resolve().parents[1] / "src/main/resources/sql"
MODULES = ("identity", "space", "system", "common", "notify", "academic",
           "reservation", "leave", "attendance", "repair", "dorm", "portal",
           "activity", "lostfound", "feedback", "ai", "analytics")

def assemble(name: str) -> None:
    parts = []
    for module in MODULES:
        part = SQL / "modules" / module / name
        if part.exists():
            parts.append(f"-- Module: {module}\n{part.read_text(encoding='utf-8').strip()}")
        elif name == "schema.sql":
            raise FileNotFoundError(part)
    prefix = "-- MySQL 8. Generated from sql/modules; edit module sources and reassemble.\n"
    if name == "data.sql":
        prefix += "-- Development/test only. Demo identities are disabled until provisioned.\n"
    with (SQL / name).open("w", encoding="utf-8", newline="\n") as handle:
        handle.write(prefix + "\n\n".join(parts) + "\n")

if __name__ == "__main__":
    for name in ("schema.sql", "data.sql"):
        assemble(name)

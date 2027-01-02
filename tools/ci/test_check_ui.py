#!/usr/bin/env python3
"""The check must pass on a clean tree and fail when a raw call is planted."""
import pathlib, tempfile
from check_ui import count

with tempfile.TemporaryDirectory() as d:
    root = pathlib.Path(d)
    src = root / "app/src/main/java/x"
    src.mkdir(parents=True)
    (src / "Ok.kt").write_text("import com.motionsalt.saltystudio.design.SaltyButton\n")
    assert count(root) == []
    (src / "Planted.kt").write_text("import androidx.compose.material3.Button\n")
    assert len(count(root)) == 1
    allow = root / "tools/ci"
    allow.mkdir(parents=True)
    (allow / "ui_allow.txt").write_text("app/src/main/java/x/Planted.kt:\n")
    assert count(root), "an entry without a reason must fail"
    (allow / "ui_allow.txt").write_text("app/src/main/java/x/Planted.kt: needed for a test\n")
    assert count(root) == []
print("check_ui tests passed")

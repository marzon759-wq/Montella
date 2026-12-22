#!/usr/bin/env python3
"""Writes js/lines.js from tools/lines.json ({id: [who, Turkish, English]})."""
import json, os
H = os.path.dirname(os.path.abspath(__file__)); L = json.load(open(f"{H}/lines.json", encoding="utf8"))
open(f"{H}/../js/lines.js", "w", encoding="utf8").write("// spoken lines: who, Turkish, English. Made from tools/lines.json, like the voices in assets/voice\nconst LINES = {\n" + ",\n".join(f"  {k}: {json.dumps(v, ensure_ascii=False)}" for k, v in L.items()) + "\n};\n")

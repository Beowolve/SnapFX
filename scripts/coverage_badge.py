"""Render the JaCoCo report's aggregate line counter as a static README badge."""

from pathlib import Path
from xml.etree import ElementTree


def render_badge(report):
    counter = report.find("./counter[@type='LINE']")
    if counter is None:
        raise ValueError("Missing report-level LINE counter")
    covered = int(counter.attrib["covered"])
    missed = int(counter.attrib["missed"])
    if min(covered, missed) < 0 or covered + missed == 0:
        raise ValueError("Invalid line counts")
    percent = f"{100 * covered / (covered + missed):.1f}%"
    return f"""<svg xmlns="http://www.w3.org/2000/svg" width="147" height="20" role="img"
     aria-label="Core line coverage: {percent}">
  <title>Core line coverage: {percent}</title>
  <clipPath id="edges"><rect width="147" height="20" rx="3"/></clipPath>
  <g clip-path="url(#edges)">
    <path fill="#555" d="M0 0h95v20H0z"/>
    <path fill="#0072b2" d="M95 0h52v20H95z"/>
  </g>
  <g fill="#fff" font-family="Verdana,DejaVu Sans,sans-serif" font-size="11" text-anchor="middle">
    <text x="47.5" y="14">core coverage</text>
    <text x="121" y="14">{percent}</text>
  </g>
</svg>
"""


if __name__ == "__main__":
    directory = Path(__file__).resolve().parents[1] / "build/reports/coverage"
    report = ElementTree.parse(directory / "core.xml").getroot()
    (directory / "html/badge.svg").write_text(render_badge(report), encoding="utf-8")

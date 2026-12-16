import unittest
from xml.etree import ElementTree

from scripts.coverage_badge import render_badge


class CoverageBadgeTest(unittest.TestCase):
    def test_uses_aggregate_lines_only(self):
        report = ElementTree.fromstring("""
            <report>
                <package><counter type="LINE" covered="1" missed="0"/></package>
                <counter type="BRANCH" covered="1" missed="1"/>
                <counter type="LINE" covered="2" missed="1"/>
            </report>
        """)
        badge = ElementTree.fromstring(render_badge(report))
        self.assertEqual("Core line coverage: 66.7%", badge.attrib["aria-label"])
        self.assertIn("66.7%", [node.text for node in badge.findall(".//{*}text")])

    def test_invalid_reports_cannot_publish_misleading_values(self):
        for counts in (None, (0, 0), (-1, 2)):
            report = ElementTree.Element("report")
            if counts:
                ElementTree.SubElement(report, "counter", type="LINE", covered=str(counts[0]), missed=str(counts[1]))
            with self.subTest(counts=counts), self.assertRaises(ValueError):
                render_badge(report)

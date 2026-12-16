import unittest

from scripts.public_api import check_javadoc, surface


class PublicApiTest(unittest.TestCase):
    def test_only_accessible_api_is_included(self):
        module = """module org.snapfx {
  exports org.snapfx;
  requires transitive javafx.controls;
  requires com.google.gson;
}"""
        declarations = """public class org.snapfx.Panel {
  protected void render();
  public static final int LIMIT = 7;
}
class org.snapfx.Helper {
}
public class org.snapfx.Helper$Nested {
}
public class org.snapfx.internal.Hidden {
}
public interface org.snapfx.Panel$Callback<T> {
  public abstract T apply();
}
"""
        api = surface(module, declarations)
        self.assertIn("requires transitive javafx.controls;", api)
        self.assertNotIn("gson", api)
        self.assertNotIn("Hidden", api)
        self.assertNotIn("Helper", api)
        self.assertIn("protected void render();", api)
        self.assertIn("LIMIT = 7;", api)
        self.assertIn("Callback<T>", api)
        self.assertNotEqual(api, surface(module, declarations.replace("render()", "render(int)")))

    def test_javadoc_covers_only_the_exported_surface(self):
        index = 'typeSearchIndex = [{"p":"org.snapfx","l":"Panel.Callback"}];'
        api = "public interface org.snapfx.Panel$Callback {"
        check_javadoc(api, index)
        with self.assertRaisesRegex(ValueError, "non-exported types"):
            check_javadoc("", index)
        with self.assertRaisesRegex(ValueError, "missing"):
            check_javadoc(api, "typeSearchIndex = [];")

    def test_empty_output_cannot_approve_an_empty_baseline(self):
        with self.assertRaises(ValueError):
            surface("module org.snapfx {\n  exports org.snapfx;\n}", "")

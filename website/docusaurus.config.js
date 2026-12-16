// @ts-check

const [stable] = require("./versions.json");
const config = {
  title: "SnapFX",
  tagline: "Lightweight JavaFX Docking Framework",
  url: "https://snapfx.org",
  baseUrl: "/",
  onBrokenLinks: "throw",
  markdown: {
    hooks: {
      onBrokenMarkdownLinks: "throw"
    }
  },
  favicon: "img/snapfx.svg",
  organizationName: "Beowolve",
  projectName: "SnapFX",
  trailingSlash: false,
  staticDirectories: ["static", "../docs/images", ".generated/assets"],
  presets: [
    [
      "classic",
      {
        docs: {
          routeBasePath: "/",
          lastVersion: stable,
          versions: {
            current: {label: "Development", path: "/", banner: "none"},
            [stable]: {label: stable + " (stable)", path: stable, banner: "none"}
          },
          sidebarPath: "./sidebars.js",
          editUrl: "https://github.com/Beowolve/SnapFX/tree/main/website/"
        },
        blog: false,
        pages: {},
        theme: {
          customCss: "./src/css/custom.css"
        }
      }
    ]
  ],
  themeConfig: {
    image: "social_media_banner.png",
    colorMode: { respectPrefersColorScheme: true },
    navbar: {
      title: "SnapFX",
      logo: {
        alt: "SnapFX Logo",
        src: "img/snapfx.svg"
      },
      items: [
        {
          to: "/getting-started",
          position: "left",
          label: "Documentation"
        },
        {to: "/gallery", label: "Gallery", position: "left"},
        {to: "/examples", label: "Cookbook", position: "left"},
        {type: "search", position: "right"},
        {type: "docsVersionDropdown", position: "right"},
        {
          href: "https://snapfx.org/api/",
          label: "API",
          position: "left"
        },
        {
          href: "https://github.com/Beowolve/SnapFX",
          label: "GitHub",
          position: "right"
        }
      ]
    },
    footer: {
      style: "dark",
      links: [
        {
          title: "Docs",
          items: [
            {
              label: "Get Started",
              to: "/getting-started"
            },
            {
              label: "Architecture",
              to: "/architecture"
            }
          ]
        },
        {
          title: "Reference",
          items: [
            {
              label: "API JavaDoc",
              href: "https://snapfx.org/api/"
            },
            {
              label: "Architecture Decisions (ADR)",
              href: "https://github.com/Beowolve/SnapFX/tree/main/docs/adr"
            }
          ]
        },
        {
          title: "Community",
          items: [
            {
              label: "GitHub Issues",
              href: "https://github.com/Beowolve/SnapFX/issues"
            }
          ]
        }
      ],
      copyright: `Copyright (c) ${new Date().getFullYear()} SnapFX contributors`
    }
  }
};

module.exports = config;

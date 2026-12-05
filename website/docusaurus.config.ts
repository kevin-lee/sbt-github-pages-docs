import {themes as prismThemes} from 'prism-react-renderer';
import type * as Preset from '@docusaurus/preset-classic';
import releaseNotesPlugin from './plugins/release-notes';
import type {LatestVersion} from './src/types/commonTypes';
import LatestVersionImported from './latestVersion.json';

const algoliaConfig = require('./algolia.config.json');
const googleAnalyticsConfig = require('./google-analytics.config.json');

const lightCodeTheme = prismThemes.nightOwlLight;
const darkCodeTheme = prismThemes.nightOwl;

const latestVersionFound = LatestVersionImported as LatestVersion;

const isEmptyObject = (obj: object) => Object.keys(obj).length === 0;

const isSearchable = !isEmptyObject(algoliaConfig);
const hasGoogleAnalytics = !isEmptyObject(googleAnalyticsConfig);
const googleAnalytics = hasGoogleAnalytics ? { 'googleAnalytics': googleAnalyticsConfig } : null;

const websiteConfig = {
  title: 'sbt-github-pages',
  tagline: 'Publish GitHub Pages with minimal effort',
  url: 'https://sbt-github-pages.kevinly.dev',
  baseUrl: '/',
  favicon: 'img/favicon.png',
  organizationName: 'Kevin-Lee', // Usually your GitHub org/user name.
  projectName: 'sbt-github-pages', // Usually your repo name.
  plugins: [
    [releaseNotesPlugin, { repoUrl: 'https://github.com/kevin-lee/sbt-github-pages' }],
  ],
  themeConfig: {
    prism: {
      theme: lightCodeTheme,
      darkTheme: darkCodeTheme,
      additionalLanguages: ['java', 'scala'],
    },
    navbar: {
      title: 'sbt-github-pages',
      logo: {
        alt: 'sbt-github-pages Logo',
        src: 'img/sbt-github-pages-logo-32x32.png',
      },
      items: [
        {
          to: 'docs/',
          activeBasePath: 'docs',
          label: 'Docs',
          position: 'right',
        },
        {
          to: '/release-notes',
          label: 'Release Notes',
          position: 'right',
        },
        {
          type: 'docsVersionDropdown',
          position: 'right',
          dropdownActiveClassDisabled: true,
        },
        {
          label: 'GitHub',
          href: 'https://github.com/Kevin-Lee/sbt-github-pages',
          position: 'right',
        },
      ],
    },
    footer: {
      style: 'dark',
      links: [
        {
          title: 'Docs',
          items: [
            {
              label: 'Getting Started',
              to: 'docs/',
            },
            {
              label: 'Config',
              to: 'docs/config/',
            },
            {
              label: 'Release Notes',
              to: '/release-notes',
            },
          ],
        },
        {
          title: 'More',
          items: [
            {
              label: 'GitHub',
              href: 'https://github.com/Kevin-Lee/sbt-github-pages',
            },
          ],
        },
      ],
      copyright: `Copyright © ${new Date().getFullYear()} sbt-github-pages, Website Built with Docusaurus.<br /><div>Some icons made by <a href="https://www.flaticon.com/authors/prettycons" title="prettycons">prettycons</a> and <a href="https://www.flaticon.com/authors/roundicons" title="Roundicons">Roundicons</a> from <a href="https://www.flaticon.com/" title="Flaticon">www.flaticon.com</a></div>`,
    },
  },
  presets: [
    [
      '@docusaurus/preset-classic',
      {
        docs: {
          path: '../generated-docs/docs/',
          sidebarPath: require.resolve('./sidebars.js'),
          lastVersion: 'current',
          versions: {
            current: {
              label: `v${latestVersionFound.version}`,
            },
          },
          // Please change this to your repo.
          // editUrl:
          //   'https://github.com/Kevin-Lee/sbt-github-pages/edit/main/website/',
        },
        theme: {
          customCss: require.resolve('./src/css/custom.css'),
        },
        ...googleAnalytics,
      },
    ],
  ],
};

if (isSearchable) {
  (websiteConfig.themeConfig as Preset.ThemeConfig).algolia = algoliaConfig;
}

module.exports = websiteConfig;
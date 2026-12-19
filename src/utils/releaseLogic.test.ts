import test from 'node:test';
import assert from 'node:assert/strict';
import {
  compareSemver,
  evaluateReleasesResponse,
  extractApkAsset,
  extractChecksumAsset,
  fetchVerifiedLatestRelease,
  filterCapabilities,
  formatBytes,
  isTrustedGitHubHttpsUrl,
  parseRepoSlug,
  resolveConfiguredRepoSlug,
  selectLatestStableRelease,
  validateSupportForm,
  type GitHubRelease,
} from './releaseLogic';
import { CAPABILITY_ITEMS } from '../data/ecosystemData';

const makeRelease = (overrides: Partial<GitHubRelease>): GitHubRelease => ({
  id: 1,
  tag_name: 'v0.1.0',
  name: 'Release 0.1.0',
  body: 'Initial release',
  published_at: '2026-12-01T10:00:00Z',
  html_url: 'https://github.com/Vitiola/Jarvis-Vip/releases/tag/v0.1.0',
  draft: false,
  prerelease: false,
  assets: [],
  ...overrides,
});

test('resolveConfiguredRepoSlug defaults cleanly to Vitiola/Jarvis-Vip', () => {
  assert.equal(resolveConfiguredRepoSlug(''), 'Vitiola/Jarvis-Vip');
  assert.equal(resolveConfiguredRepoSlug('invalid'), 'Vitiola/Jarvis-Vip');
  assert.equal(resolveConfiguredRepoSlug('https://github.com/Vitiola/Jarvis-Vip'), 'Vitiola/Jarvis-Vip');
});

test('parseRepoSlug accepts valid slugs and GitHub URLs and rejects invalid inputs', () => {
  assert.equal(parseRepoSlug('Vitiola/Jarvis-Vip'), 'Vitiola/Jarvis-Vip');
  assert.equal(parseRepoSlug('https://github.com/jarvis-org/jarvis.git'), 'jarvis-org/jarvis');
  assert.equal(parseRepoSlug('not-a-repo'), null);
  assert.equal(parseRepoSlug(''), null);
  assert.equal(parseRepoSlug('owner/repo/extra'), null);
});

test('compareSemver orders semantic tags accurately', () => {
  assert.equal(compareSemver('0.1.0', 'v0.2.0'), -1);
  assert.equal(compareSemver('v1.2.0', '1.2.0'), 0);
  assert.equal(compareSemver('2.0.1', '1.9.9'), 1);
});

test('selectLatestStableRelease excludes drafts and prereleases', () => {
  const releases = [
    makeRelease({ id: 1, tag_name: 'v0.1.0' }),
    makeRelease({ id: 2, tag_name: 'v2.0.0-beta.1', prerelease: true }),
    makeRelease({ id: 3, tag_name: 'v3.0.0', draft: true }),
    makeRelease({ id: 4, tag_name: 'v1.1.0' }),
  ];
  const latest = selectLatestStableRelease(releases);
  assert.equal(latest?.tag_name, 'v1.1.0');
  assert.equal(selectLatestStableRelease([releases[1], releases[2]]), null);
});

test('extractApkAsset rejects unsigned, zip, html, zero-byte, and untrusted URLs', () => {
  assert.equal(
    isTrustedGitHubHttpsUrl('https://github.com/Vitiola/Jarvis-Vip/releases/download/v1/JARVIS.apk'),
    true
  );
  assert.equal(
    isTrustedGitHubHttpsUrl('http://github.com/Vitiola/Jarvis-Vip/releases/download/v1/JARVIS.apk'),
    false
  );
  assert.equal(isTrustedGitHubHttpsUrl('https://evil.example.com/fake.apk'), false);

  const badAssetsRelease = makeRelease({
    assets: [
      {
        name: 'JARVIS-unsigned.apk',
        size: 12_000_000,
        browser_download_url: 'https://github.com/Vitiola/Jarvis-Vip/releases/download/v1/JARVIS-unsigned.apk',
      },
      {
        name: 'source.zip',
        size: 4_000_000,
        content_type: 'application/zip',
        browser_download_url: 'https://github.com/Vitiola/Jarvis-Vip/releases/download/v1/source.zip',
      },
      {
        name: 'fake.apk',
        size: 12_000_000,
        content_type: 'text/html',
        browser_download_url: 'https://github.com/Vitiola/Jarvis-Vip/releases/download/v1/fake.apk',
      },
      {
        name: 'empty.apk',
        size: 0,
        browser_download_url: 'https://github.com/Vitiola/Jarvis-Vip/releases/download/v1/empty.apk',
      },
      {
        name: 'untrusted.apk',
        size: 12_000_000,
        browser_download_url: 'https://evil.example.com/untrusted.apk',
      },
    ],
  });
  assert.equal(extractApkAsset(badAssetsRelease), null);

  const trusted = makeRelease({
    assets: [
      {
        name: 'JARVIS-v0.1.0.apk',
        size: 18_874_368,
        download_count: 42,
        content_type: 'application/vnd.android.package-archive',
        browser_download_url: 'https://github.com/Vitiola/Jarvis-Vip/releases/download/v0.1.0/JARVIS-v0.1.0.apk',
      },
      {
        name: 'SHA256SUMS.txt',
        size: 120,
        browser_download_url: 'https://github.com/Vitiola/Jarvis-Vip/releases/download/v0.1.0/SHA256SUMS.txt',
      },
    ],
  });
  const apk = extractApkAsset(trusted);
  assert.ok(apk);
  assert.equal(apk.name, 'JARVIS-v0.1.0.apk');
  assert.equal(apk.sizeLabel, '18.0 MB');
  assert.equal(extractChecksumAsset(trusted)?.name, 'SHA256SUMS.txt');
});

test('evaluateReleasesResponse handles empty, prerelease-without-apk, test-build, missing-apk, and stable priority', () => {
  assert.deepEqual(evaluateReleasesResponse([]), {
    status: 'preparing',
    reason: 'no-releases',
    release: null,
  });
  assert.equal(
    evaluateReleasesResponse([makeRelease({ prerelease: true, assets: [] })]).status,
    'preparing'
  );
  assert.equal(
    evaluateReleasesResponse([makeRelease({ assets: [] })]).status,
    'preparing'
  );

  const testOnly = evaluateReleasesResponse([
    makeRelease({
      tag_name: 'v0.1.0-test',
      prerelease: true,
      assets: [
        {
          name: 'JARVIS-v0.1.0-test-debug.apk',
          size: 9_437_184,
          browser_download_url:
            'https://github.com/Vitiola/Jarvis-Vip/releases/download/v0.1.0-test/JARVIS-v0.1.0-test-debug.apk',
        },
      ],
    }),
  ]);
  assert.equal(testOnly.status, 'ready');
  if (testOnly.status === 'ready') {
    assert.equal(testOnly.channel, 'test');
    assert.equal(testOnly.apk.name, 'JARVIS-v0.1.0-test-debug.apk');
  }

  const stableAndTest = evaluateReleasesResponse([
    makeRelease({
      id: 2,
      tag_name: 'v0.2.0-test',
      prerelease: true,
      assets: [
        {
          name: 'JARVIS-v0.2.0-test-debug.apk',
          size: 9_437_184,
          browser_download_url:
            'https://github.com/Vitiola/Jarvis-Vip/releases/download/v0.2.0-test/JARVIS-v0.2.0-test-debug.apk',
        },
      ],
    }),
    makeRelease({
      id: 1,
      tag_name: 'v0.1.0',
      prerelease: false,
      assets: [
        {
          name: 'JARVIS-v0.1.0.apk',
          size: 10_485_760,
          browser_download_url:
            'https://github.com/Vitiola/Jarvis-Vip/releases/download/v0.1.0/JARVIS-v0.1.0.apk',
        },
      ],
    }),
  ]);
  assert.equal(stableAndTest.status, 'ready');
  if (stableAndTest.status === 'ready') {
    assert.equal(stableAndTest.channel, 'stable');
    assert.equal(stableAndTest.release.tag_name, 'v0.1.0');
  }
});

test('fetchVerifiedLatestRelease handles rate limiting and network failures gracefully', async () => {
  const rateLimited = await fetchVerifiedLatestRelease('Vitiola/Jarvis-Vip', async () =>
    new Response('Rate limited', { status: 403 })
  );
  assert.equal(rateLimited.status, 'rate-limited');

  const offline = await fetchVerifiedLatestRelease('Vitiola/Jarvis-Vip', async () => {
    throw new Error('Offline');
  });
  assert.equal(offline.status, 'error');

  const empty = await fetchVerifiedLatestRelease('Vitiola/Jarvis-Vip', async () =>
    new Response(JSON.stringify([]), { status: 200 })
  );
  assert.equal(empty.status, 'preparing');
});

test('formatBytes, filterCapabilities, and validateSupportForm remain intact', () => {
  assert.equal(formatBytes(15 * 1024 * 1024), '15.0 MB');
  assert.equal(filterCapabilities(CAPABILITY_ITEMS, 'free-local').length > 0, true);
  assert.deepEqual(
    validateSupportForm({
      email: 'engineer@example.com',
      category: 'Security report',
      message: 'Verified signing fingerprint against docs.',
    }),
    {}
  );
});

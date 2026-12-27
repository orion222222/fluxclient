/* ============================================================
   Fluxus — single-file app
   Edit CONFIG to add tabs, stashes, browsers or forms.
   ============================================================ */

// Snapshot before anything mutates the DOM: the launch screen writes this exact
// document into a new tab, so the copy has to be the source, not the painted page.
const LAUNCH_SRC = '<!doctype html>\n' + document.documentElement.outerHTML;

const CONFIG = {
  version: '0.4.5',
  links: {
    // TODO: swap in your permanent invite
    discord: 'https://discord.gg/',
    yappin: 'https://yappin.gg',
    doc: 'https://docs.google.com/document/d/1Phy3yXJga_sseVZSqFjUtFWwfiJ-JigqXANz4k2mjf8/edit?usp=sharing'
  },
  // Paste the "embed" URLs from Google Forms here (or link them live in Settings).
  forms: {
    suggestions: 'https://docs.google.com/forms/d/e/1FAIpQLSfbDQAueds8hStGloOt2b_y0slBdwcYOEJM3rOJo8hqZazXRQ/viewform?embedded=true',
    help: 'https://docs.google.com/forms/d/e/1FAIpQLSfBHmjuj9wXPTVkeiEWSakB_IBMs3GUJaIoE-RXTDcS31t9Nw/viewform?embedded=true'
  },
  changelog: [
    {
      version: 'v0.4.5 — youtube plays in the page',
      date: '2026 · youtube',
      items: [
        ['fix', 'Videos open in the page player now instead of the floating mini player. The build is framed from the server by url rather than injected as srcdoc, so the client has a real address to route against.'],
        ['fix', 'That also removes the last of the \u201cInvalid base URL\u201d failures \u2014 nothing inside the build has to guess a base any more.'],
        ['new', 'The tab checks /api before framing, so a dead or api-less source is reported up front instead of loading an error page inside the frame.']
      ]
    },
    {
      version: 'v0.4.4 — youtube sings',
      date: '2026 · youtube',
      items: [
        ['new', 'Build works end to end now. The published build takes its api base from the page that frames it, so the tab points it at your server and the client inside loads Home, search, thumbnails and streams through that one origin.'],
        ['fix', 'The build is revalidated on open instead of trusted from cache, so a fix published to the cdn reaches the tab without clearing site data.'],
        ['fix', 'A framed build that is only slow to sign in is no longer reported as broken \u2014 it now gets twenty seconds on its loading screen before the tab offers the way out.'],
        ['fix', 'Opening a video inside the framed build used to fail with \u201cInvalid base URL\u201d \u2014 a srcdoc frame has no real address to resolve links against, so the tab now hands the build one and every relative link lands on your server.'],
        ['new', 'Server side, serve.py takes PORT and answers CORS, so it can sit behind a paas or serve a build that another page frames.']
      ]
    },
    {
      version: 'v0.4.3 — youtube on TypeType',
      date: '2026 · youtube',
      items: [
        ['new', 'The YouTube tab speaks TypeType now. Paste a server in Source and the tab frames it as it is — search, streams and sign-in — while Build keeps the Fluxus-skinned copy of the same client pointed at that server.'],
        ['fix', 'Build no longer pretends a static host can run it on its own: with no server set it says so, with the two ways out (paste a server, or use the embed player) on the card instead of a dead end.'],
        ['new', 'Embeds stay the default and still need nothing but the page.']
      ]
    },
    {
      version: 'v0.4.2 — youtube opens',
      date: '2026 · youtube',
      items: [
        ['fix', 'The YouTube tab opens on the embed player again. The hosted build is frontend only and wants an /api server a static host never has, so it parked on a dead-end card; the tab now starts on search and embeds, and asking for the build drops back to them when its server is missing.'],
        ['new', 'Source still frames a host that runs that server, and clearing the field returns to the embed player.']
      ]
    },
    {
      version: 'v0.4.1 — st4tue’s shelf',
      date: '2026 · games',
      items: [
        ['new', 'St4tue’s Collection is live — three single-file ports from orion222222/ports: Boil Noodles at Night, Rocket League and Beach Buggy Racing.'],
        ['new', 'Each port keeps its own CDN base, so the builds stream from the repos that hold their wasm instead of asking for a download.'],
        ['new', 'The library is thirteen shelves wide; the home copy and the credits follow it.']
      ]
    },
    {
      version: 'v0.4.0 — credits + publish pass',
      date: '2026 \u00b7 about',
      items: [
        ['new', 'A credits page. Every game shelf, proxy, mirror and font this build leans on, named next to the handle that runs it, with St4tue at the top as owner and builder.'],
        ['new', 'Reachable from the Credits button on the homepage, the line under the title, and the URL \u2014 #/credits.'],
        ['new', 'The Discord and yappin.gg logos open a coming soon card instead of pointing at an invite that does not exist yet.'],
        ['fix', 'Publishing pass: author and og tags in the head, and the last of the beta wording is gone from the homepage and the settings chip.']
      ]
    },
    {
      version: 'v0.3.9 — seraph takes the shelf',
      date: '2026 \u00b7 games',
      items: [
        ['gone', 'The Lumin shelf is pulled. Its SDK minted a new play link every session and the shelf was never worth the moving parts.'],
        ['new', 'Seraph now sits last in the stash grid, the slot Lumin left behind. 501 games, each one a folder under games/ with its cover from images/thumbnails.'],
        ['fix', 'Seraph\u2019s count reads 501 now instead of a rounded 500.'],
        ['fix', 'A stash frame that fails to build still falls back to a blank stage with the reason instead of hanging on "loading frame".']
      ]
    },
    {
      version: 'v0.3.7 — bring your own proxy',
      date: '2026 \u00b7 browser',
      items: [
        ['new', 'Add your own browsers: a name and a link, saved in this browser only. They sit beside the built-in four on the browser page, in the change-browser rail and in the default-browser picker.'],
        ['new', 'Rename or remove your own entries from their card \u2014 removing one that was your default hands the default back to Refract.'],
        ['fix', 'Links are tidied up on save: a bare domain gets https://, and anything that is not http or https is refused.']
      ]
    },
    {
      version: 'v0.3.6 — two doors',
      date: '2026 \u00b7 launch',
      items: [
        ['new', 'The site opens on a chooser: About:blank or Blob:. Both run the arcade in a new tab that carries that URL, so the address bar never shows where it came from.'],
        ['new', 'A launched copy keeps its route in memory instead of the address bar \u2014 the tab stays exactly the URL you picked while you move around inside.'],
        ['fix', 'If the popup is blocked the chooser offers to stay in the current tab instead, and Escape does the same.']
      ]
    },
    {
      version: 'v0.3.5 — 4games',
      date: '2026 \u00b7 library',
      items: [
        ['new', 'New stash: 4games. 263 single-file games with covers, read straight from its math.json manifest.'],
        ['new', 'Every 4games entry carries a second source \u2014 the mirror repo, or the project\u2019s own CDN when a file is too big for jsDelivr \u2014 and the player walks the list before giving up.'],
        ['fix', 'The frame sniffer no longer rejects single-file games that open straight into a script tag.']
      ]
    },
    {
      version: 'v0.3.4 — shorts',
      date: '2026 · youtube',
      items: [
        ['new', 'Shorts is the three-slot stack from Hexorod/youtubeshorts: one slot per screen, scroll or press up / down and the frames rotate.'],
        ['new', 'Every slot carries the original controls — up, heart, down, favorites, YouTube — rebuilt in the arcade skin.'],
        ['new', 'The heart saves to the same list the Saved tab reads, and saved tiles gained a Play button next to Remove.'],
        ['fix', 'Embeds stopped dying with error 153. The player now sends the site origin instead of no referrer at all.'],
        ['fix', 'Shorts that refuse to embed are retired quietly and skipped, with a counter in the bar.']
      ]
    },
    {
      version: 'v0.3.3 — no badge',
      date: '2026 · home',
      items: [
        ['fix', 'The beta pill above the wordmark is gone. The homepage now opens straight onto the title.']
      ]
    },
    {
      version: 'v0.3.2 — trimmed',
      date: '2026 · library',
      items: [
        ['fix', 'The Minecraft section is gone. The Eaglercraft stash and its sixteen builds and clients were removed from the games page, along with its count entry.'],
        ['fix', 'Nine stashes left: GN-Math, Darknux, UGS, ProjectScratch, Noah\u2019s Hub, Seraph, Maybe Truffled, Chicken Kings Vault and StrongDog.']
      ]
    },
    {
      version: 'v0.3.1 — quiet rooms',
      date: '2026 · settings',
      items: [
        ['new', 'Game pages wear a school name. The tab reads something like "Lab Report Draft - Google Docs" while the player header still shows the real game. Each game keeps the same name, so it does not shuffle under you.'],
        ['new', 'Hide game names in the address bar. Game links turn into short codes (the map from code to game stays in this browser), so history and sync never spell out what you played. Switched on by itself while the tab cloak is on.'],
        ['new', 'Shape settings: corners (sharp, soft, round), density, taskbar labels on or off, and the title glow.'],
        ['new', 'Two more skins — Ink and Sepia — for seven in total.'],
        ['new', 'A General tab: choose the landing page, keep the screen awake while a game is open, open games straight into a new tab, and reset every setting without touching saves or playlists.'],
        ['fix', 'The tab title now follows the route instead of waiting for the next settings change.']
      ]
    },
    {
      version: 'v0.3.0 — music',
      date: '2026 · audio',
      items: [
        ['new', 'A Music tab. Search YouTube, hit play, and it plays as audio — no video, no second window.'],
        ['new', 'A queue you build as you go: play now, add to queue, remove, clear, shuffle and repeat (off, all, one).'],
        ['new', 'Playlists. Name the queue and it is saved on this device; load one back with a click.'],
        ['new', 'The player bar floats above the taskbar and the queue keeps playing when you leave the page. On every other tab a small card in the corner shows what is on, with prev, play and next.'],
        ['new', 'Search uses the same stack as YouTube: piped mirrors first, then the worker, so pasting a link or an id works too.'],
        ['new', 'Queue, playlists, shuffle and repeat survive a reload — and it remembers which track you were on.']
      ]
    },
    {
      version: 'v0.2.3 — quiet hovers',
      date: '2026 · cloak',
      items: [
        ['new', 'Hovering no longer names anything. Tooltips are stripped and the status-bar link preview is blanked, so the browser cannot tell on you.'],
        ['new', 'Links still work: the real address is put back the instant you press the mouse, so ctrl-click, middle-click and keyboard open all behave.'],
        ['new', 'New switch in Privacy → Cloak tab: "Hide hover details", on by default and forced on whenever the cloak is on.'],
        ['fix', 'The cloak now covers the whole tab, not just its title — including what a hover would have said.']
      ]
    },
    {
      version: 'v0.2.2 — lettered search',
      date: '2026 · type',
      items: [
        ['new', 'Search bars now speak the house lettering: the placeholder on the FMHY search, the stash library and YouTube reads with ₳ and the ringed ⓤ.'],
        ['new', 'An input can only paint one flat run of text, so the placeholder is a cloned overlay sitting over the field. It disappears the moment you type.'],
        ['new', 'The accessible name is preserved — the field keeps the original wording as its label.']
      ]
    },
    {
      version: 'v0.2.1 — full wiki',
      date: '2026 · mirror',
      items: [
        ['new', 'The FMHY tab now holds the wiki itself, not just its index: all 18 pages and 11,237 links, rendered inside the arcade.'],
        ['new', 'Page tabs across the top switch between Adblocking, AI, Movies, Music, Gaming, Reading, Downloading, Torrenting, Educational, Android, Linux, Non-English, Misc, Storage, Grading, Backups and Discord.'],
        ['new', 'The search box scans every link in every page at once and lists the matches with the page they came from.'],
        ['new', 'Deep links work too — #/fmhy/gaming opens straight to a section.'],
        ['new', 'The wiki is packed into the file gzipped, so 1.4 MB of markdown costs about 550 KB on disk.']
      ]
    },
    {
      version: 'v0.3.2 — embeds',
      date: '2026 · fallback',
      items: [
        ['new', 'When the hosted build cannot reach its server, the tab now says so and offers both ways forward: paste the address of a host that runs the server, or watch with plain embeds.'],
        ['new', 'The embed view searches through public piped mirrors and plays through youtube\'s own embed, so it needs no backend at all. Paste a link and it opens straight away.'],
        ['fix', 'The build, the embed view and whichever one you picked survive a reload.']
      ]
    },
    {
      version: 'v0.3.1 — source',
      date: '2026 · own host',
      items: [
        ['new', 'The cdn build is frontend only: it boots against /api on its own origin and never leaves its session screen on a static host. Source, on the tab bar, now takes the address of a host that runs that server and frames it directly.'],
        ['new', 'Empty source falls back to the cdn build, and Use the cdn build clears the field again. Reload and New tab follow whichever one is active.'],
        ['fix', 'The session-screen note is no longer a dead end: it says what is missing and the source field is one click away.']
      ]
    },
    {
      version: 'v0.3.0 — youtube, hosted',
      date: '2026 · one frame',
      items: [
        ['new', 'The YouTube tab no longer carries its own search, shorts and saved pages. It hosts the single-file watch build from github.com/orion222222/typer1 instead.'],
        ['new', 'jsDelivr serves .html as text/plain with nosniff, so an <iframe src> would paint source code. The file is fetched once and injected as a document, which keeps it on this origin so its own storage works.'],
        ['new', 'The build is about 15 MB, cached by the browser after the first visit, and the bar shows the size and the fetch progress.'],
        ['new', 'Reload restarts the build, New tab opens a copy on its own, and a live frame is kept across re-renders so switching tabs does not restart it.'],
        ['new', 'If the build parks on its session screen the bar says so: it expects an /api backend on its own origin, which a static host does not have.'],
        ['fix', 'Removed the watch transport, resume points, shorts ranking and saved grid that used to live here.']
      ]
    },
    {
      version: 'v0.2.1 — watch and listen',
      date: '2026 · youtube + music',
      items: [
        ['new', 'YouTube watch now has a real transport under the player: play/pause, back and forward 10s, a scrubber with running time, and a mute that sticks.'],
        ['new', 'Videos pick up where you stopped. Continue watching keeps the last six unfinished videos on the watch tab, and Start over drops the bookmark.'],
        ['new', 'Up next lists the rest of the search under the player, and Play all runs the whole result list.'],
        ['new', 'Saved videos got a filter box, newest/A-Z sorting, a resume bar on each card, JSON export and a clear-all.'],
        ['new', 'Shareable watch links: #/youtube?v=ID opens a video, #/youtube?tab=saved opens a tab.'],
        ['new', 'Music has volume and mute in the player bar, a queue total time, move up/down, and Play next on every result.'],
        ['new', 'Recently played keeps the last 30 tracks, and playlists can be renamed, shuffle-played, and exported or imported as fluxus-music-library.json.'],
        ['new', 'Trending chips filter Audius by genre and by week, month or all time.'],
        ['new', 'Keyboard: space, left and right, n, p and m work on both watch and music.']
      ]
    },
    {
      version: 'v0.2.0 — fmhy',
      date: '2026 · index',
      items: [
        ['new', 'FMHY is live. The tab carries the full section index from github.com/fmhy/FMHY: 19 sections, each opening its wiki page in a new tab.'],
        ['new', 'Search FMHY, Edit FMHY, Selfhost FMHY and the Site Hunting Guide sit at the top as quick links.'],
        ['new', 'A filter box narrows the cards as you type — try "torrent" or "android".'],
        ['new', 'Every link opens in a new tab with noopener, and the footer credits the source repo.']
      ]
    },
    {
      version: 'v0.1.9 — art wall',
      date: '2026 · backdrop',
      items: [
        ['new', 'The background is now a wall of game covers pulled from the stashes, grayscale and dimmed so it never fights the page.'],
        ['new', 'It is decoration only: the layer is pointer-events:none, aria-hidden and unlinked, so nothing behind the page can be clicked, focused or dragged.'],
        ['new', 'Sharp on the home page, blurred into texture on the pages that carry cards and text.'],
        ['new', 'Appearance → Custom background now has "Game art" first, and you can still switch back to pixel drift, grid, an image or none.']
      ]
    },
    {
      version: 'v0.1.8 — grandstander',
      date: '2026 · type change',
      items: [
        ['new', 'The wordmark and page headings now use Grandstander, a rounded display face, instead of the pixel font.'],
        ['new', 'The title sits still: the side-to-side and up-down wobble is parked. Appearance still has the toggle if you want it back.'],
        ['new', 'Dropped two font requests (Press Start 2P and VT323 were no longer doing any work), so the page loads lighter.']
      ]
    },
    {
      version: 'v0.1.8 \u2014 legoshi\u2019s shelf',
      date: '2026 \u00b7 collection drop',
      items: [
        ['new', 'Legoshi\u2019s Collection joins the library \u2014 five single-file builds from orion222222/games, covers pulled from its images folder.'],
        ['new', 'Suzy Says and Lucky Strike Casino stream and play like any other stash game.'],
        ['new', 'Casualties Unknown, ScritchyScratchy and TCG Card Shop Simulator are release downloads, so the player hands you the file instead of faking a frame.'],
        ['new', 'Cards show the build size, and release-only builds say GET instead of PLAY.'],
        ['new', 'Game cards are real links now: middle-click and open-in-new-tab work, and coverless games get a monogram tile instead of a random blob.'],
        ['fix', 'A game opened in a new tab opens that game, not whatever page the tab was last on.']
      ]
    },
    {
      version: 'v0.1.7 — lettering',
      date: '2026 · house type',
      items: [
        ['new', 'Every A in the interface is now ₳ and every U is ⓤ — titles, labels, buttons, game names, all of it.'],
        ['new', 'The circled u is drawn in CSS, so it renders on systems whose fonts have never heard of U+24E4.'],
        ['new', 'Typed text and input fields are untouched: searching for "aurora" still works normally.'],
        ['new', 'The taskbar is anchored dead centre, measured equal left and right margins at 1280, 1440 and 1512 px.']
      ]
    },
    {
      version: 'v0.1.6 — fluxus',
      date: '2026 · rebrand build',
      items: [
        ['new', 'The arcade is now Fluxus: new name, new pixel F icon, and the same black-and-white shell.'],
        ['new', 'The taskbar is one centred cluster again — every tab plus settings sits in the middle of the screen.'],
        ['new', 'yappin.gg and Discord logos are drawn inline, so the page no longer fetches a logo from anyone else.'],
        ['new', 'The homepage is down to the title, changelogs, our doc and one random game button. No stash wall.'],
        ['new', 'Random game rolls a stash and drops you straight into a game, skipping the library.'],
        ['new', 'Privacy pass: no referrer leaves the page, game and browser frames are sandboxed with no route back into this tab, and quiet history stops the back button from keeping a trail.'],
        ['new', 'Settings now says plainly what a page cannot hide — DNS, TLS names, device agents and screen recording.']
      ]
    },
    {
      version: 'v0.1.6 — 3kh0 shelf',
      date: '2026 · library drop',
      items: [
        ['new', '3kh0 is live \u2014 143 games and their artwork, mapped from the shelf\u2019s own config/games.json.'],
        ['new', 'Release-only builds (ScritchyScratchy, Casualties Unknown, TCG Card Shop Simulator) now stream in place through a mirror instead of handing over a download.'],
        ['fix', 'Large builds no longer fail on Unity\u2019s relative URL lookups \u2014 the framed copy carries a real base URL.'],
        ['fix', 'Stash art keeps its hard pixel edges instead of soft upscaling.']
      ]
    },
    {
      version: 'v0.1.5 — youtube pass',
      date: '2026 · watch build',
      items: [
        ['new', 'YouTube search: type a title and it lists matches with art, channel and a save button; paste a link or an 11-char ID and it plays straight away.'],
        ['new', 'The shorts feed now ranks itself. Saves, watch time, re-watches and quick skips all feed a local profile, and topics bleed into the score.'],
        ['new', 'Recently seen shorts drop to the back of the queue, so the feed stops repeating itself.'],
        ['new', 'The shorts rail shows the live signal score for each short, plus a re-rank button.'],
        ['new', 'Saved videos keep their title, channel and art, and the saved tab can play the whole list back to back.'],
        ['new', 'Videos advance on their own when they end, and j / k / f / m work on the shorts stage.']
      ]
    },
    {
      version: 'v0.1.4 — settings pass',
      date: '2026 · config build',
      items: [
        ['new', 'Appearance grew up: five themes, accent colors with a custom picker, and four background modes.'],
        ['new', 'Custom background takes an image URL or an upload, with a dim control so the UI stays readable.'],
        ['new', 'Title speed, pixel cursor and a solid dock joined the appearance panel.'],
        ['new', 'Privacy gained a panic button with three hotkeys and three decoy pages, plus a cloak tab with its own title and favicon.'],
        ['new', 'Clear on exit wipes saves, cache and settings when the tab closes.'],
        ['new', 'Two browsers added: InvsiBrowser and Aether, which cycles three study-portal mirrors from the rail.']
      ]
    },
    {
      version: 'v0.1.3 — art, totals, youtube',
      date: '2026 · library pass',
      items: [
        ['new', 'Every stash card now carries artwork pulled from its own CDN.'],
        ['new', 'The homepage counts the library: a running total plus a per-stash tally you can click straight into.'],
        ['new', 'YouTube is live: paste a link, or scroll the shorts feed ported from Hexorod/youtubeshorts.'],
        ['new', 'Shorts navigate by wheel, arrow keys or the side rail, and favorite anything to a saved grid.'],
        ['fix', 'UGS ships no artwork, so its card falls back to a generated pixel tile instead of a blank panel.']
      ]
    },
    {
      version: 'v0.1.2 — four more stashes',
      date: '2026 · library drop',
      items: [
        ['new', 'Seraph is live — 500 games read straight from its catalog, covers and genres included.'],
        ['new', 'Maybe Truffled is live — the whole 6,000-entry library, icons and off-site hosts included.'],
        ['new', 'Chicken Kings Vault joins — 820 single-file games mapped from one manifest.'],
        ['new', 'StrongD0g joins — 250+ games with covers, scraped from its own index page.'],
        ['new', 'Tools is live: emulators, a Flash player, a Windows 11 sandbox and more from the Seraph app shelf.'],
        ['fix', 'Back from a game returns to the stash you were in, search and scroll position intact.']
      ]
    },
    {
      version: 'v0.1.1 — modern shell',
      date: '2026 · ui pass',
      items: [
        ['new', 'Every surface rebuilt on a modern monochrome system: rounded panels, hairline borders, glass fills and soft shadows.'],
        ['new', 'The pixel title stays — now with a soft glow and a 60fps drift loop that moves it side to side and up and down at once.'],
        ['new', 'Taskbars became a floating glass dock and a collapsible rail with pill buttons and an active-state glow.'],
        ['new', 'Cards, switches, tabs, modals and toasts all animate on smooth eased transitions instead of hard steps.'],
        ['new', 'Game covers ease in on hover and the play affordance fades up; the grid backdrop is gone, replaced by faint pixels drifting up from the bottom.'],
        ['fix', 'Switches, tabs and theme cards no longer snap between states.']
      ]
    },
    {
      version: 'v0.1.0 — public beta',
      date: '2026 · beta build',
      items: [
        ['new', 'Monochrome pixel shell with a bottom taskbar and a collapsible left rail.'],
        ['new', 'Home screen with drifting pixel title, changelogs modal and our doc button.'],
        ['new', 'Games page with landscape stash cards — hover a card for the game count and description.'],
        ['new', 'Six live stashes wired to their CDNs: GN-Math, Darknux, UGS, ProjectScratch, Noah\u2019s Hub, Eaglercraft.'],
        ['new', 'Game player with save / export / import of progress as .json plus detached tabs.'],
        ['new', 'Hidden browser with hidden URLs, browser switcher and open-in-about:blank.'],
        ['new', 'Pixel settings for appearance, privacy, suggestions and help.'],
        ['soon', 'YouTube and FMHY are queued for the next build.'],
        ['soon', 'Coming soon stashes: Now.gg, dahub, emulated, 3hk0.']
      ]
    },
    {
      version: 'v0.0.x — private tests',
      date: 'before beta',
      items: [
        ['new', 'Layout experiments, dock prototypes and stash CDN research.'],
        ['fix', 'Dropped the old rounded UI — everything is now square and pixel-crisp.']
      ]
    }
  ],
  stashes: [
    {
      id: 'gnmath',
      name: 'GN-Math',
      art: 'https://cdn.jsdelivr.net/gh/freebuisness/covers@main/33.png',
      tag: 'jsdelivr · zones',
      desc: 'The classic GN-Math stash. Hundreds of browser games, cover art included, all served straight from the CDN.',
      loader: 'zones',
      zones: [
        'https://cdn.jsdelivr.net/gh/freebuisness/assets@main/zones.json',
        'https://cdn.jsdelivr.net/gh/freebuisness/assets@latest/zones.json',
        'https://cdn.jsdelivr.net/gh/freebuisness/assets@master/zones.json'
      ],
      covers: 'https://cdn.jsdelivr.net/gh/freebuisness/covers@main',
      html: 'https://cdn.jsdelivr.net/gh/freebuisness/html@main'
    },    {
      id: 'darknux',
      name: 'Darknux',
      art: 'https://cdn.jsdelivr.net/gh/daknux/covers@main/1.png',
      tag: 'jsdelivr · zones',
      desc: 'Sonic hacks, ports and emulator zones. Big library, crisp covers, one click to play.',
      loader: 'zones',
      zones: [
        'https://cdn.jsdelivr.net/gh/daknux/assets@latest/zones.json',
        'https://cdn.jsdelivr.net/gh/daknux/assets@master/zones.json',
        'https://cdn.jsdelivr.net/gh/daknux/assets/zones.json'
      ],
      covers: 'https://cdn.jsdelivr.net/gh/daknux/covers@main',
      html: 'https://cdn.jsdelivr.net/gh/daknux/html@main'
    },    {
      id: 'ugs',
      name: 'UGS',
      art: '',
      tag: 'jsdelivr · singlefile',
      desc: 'The UGS single-file collection. Thousands of HTML games with no cover art — just raw playable files.',
      loader: 'ugs',
      manifest: 'https://cdn.jsdelivr.net/gh/bubbls/ugs-singlefile@main/games.js',
      base: 'https://cdn.jsdelivr.net/gh/bubbls/ugs-singlefile@main/UGS-Files'
    },    {
      id: 'scratch',
      name: 'ProjectScratch',
      art: 'https://uploads.scratch.mit.edu/get_image/project/10128407_480x360.png',
      tag: 'scratch · ids',
      desc: 'Scratch projects played through the official embed player. Project IDs land in the next drop.',
      loader: 'scratch',
      ids: [
        { id: '10128407', name: 'Paper Minecraft' }
      ]
    },    {
      id: 'noah',
      name: 'Noah\u2019s Hub',
      art: 'https://cdn.jsdelivr.net/gh/NoahsAmazingTutoringHelp/Noahs-Calculus-Tutor@master/images/1.jpg',
      tag: 'jsdelivr · manifest',
      desc: 'Noah\u2019s tutoring hub stash — 400+ games with covers, authors and descriptions baked in.',
      loader: 'noah',
      manifest: 'https://cdn.jsdelivr.net/gh/NoahsAmazingTutoringHelp/Noahs-Calculus-Tutor@master/js/games.js',
      base: 'https://cdn.jsdelivr.net/gh/NoahsAmazingTutoringHelp/Noahs-Calculus-Tutor@master/games/',
      covers: 'https://cdn.jsdelivr.net/gh/NoahsAmazingTutoringHelp/Noahs-Calculus-Tutor@master/images/'
    },    {
      id: 'truffled',
      name: 'Maybe Truffled',
      art: 'https://cdn.jsdelivr.net/gh/lauraevan/greatestgreatest-revive@main/icons/hollow-knight.webp',
      tag: 'jsdelivr · catalog',
      desc: 'The Truffled library, 6,000 entries deep. Icons included, some titles hosted off-site.',
      loader: 'truffled',
      catalog: 'https://cdn.jsdelivr.net/gh/lauraevan/greatestgreatest-revive@main/games-data.js',
      base: 'https://cdn.jsdelivr.net/gh/lauraevan/greatestgreatest-revive@main/'
    },    {
      id: 'chickenkings',
      name: 'Chicken Kings Vault',
      art: 'https://cdn.jsdelivr.net/gh/carbonicality/ChickenKingsVault@main/gameimages/2048.png',
      tag: 'jsdelivr · manifest',
      desc: 'The Chicken Kings Vault. 820 single-file games with cover art, all mapped from one manifest.',
      loader: 'ckv',
      manifest: 'https://cdn.jsdelivr.net/gh/carbonicality/ChickenKingsVault@main/games.json',
      base: 'https://cdn.jsdelivr.net/gh/carbonicality/ChickenKingsVault@main/gamefiles/',
      covers: 'https://cdn.jsdelivr.net/gh/carbonicality/ChickenKingsVault@main/gameimages/'
    },    {
      id: 'strongdog',
      name: 'StrongD0g',
      art: 'https://cdn.jsdelivr.net/gh/strongdoggames/strongdog.github.io@master/img/drivemad.jpg',
      tag: 'jsdelivr · catalog',
      desc: 'StrongD0g\u2019s page, 250+ games with covers, scraped from its own index.',
      loader: 'strongdog',
      catalog: 'https://cdn.jsdelivr.net/gh/strongdoggames/strongdog.github.io@master/index.html',
      base: 'https://cdn.jsdelivr.net/gh/strongdoggames/strongdog.github.io@master/'
    },    {
      id: 'fourgames',
      name: '4games',
      art: 'https://ik.imagekit.io/nowebfilternovember/images2048.png',
      tag: 'jsdelivr \u00b7 math.json',
      desc: '4games \u2014 260 single-file browser games with covers, mapped from one math.json manifest. Two repo mirrors behind it.',
      loader: 'fourgames',
      manifest: 'https://cdn.jsdelivr.net/gh/learningapi/mathassignments@main/math.json',
      base: 'https://cdn.jsdelivr.net/gh/learningapi/mathassignments@main/',
      mirror: 'https://cdn.jsdelivr.net/gh/electricxmaxx/mathassignments@main/'
    },    {
      id: 'seraph',
      name: 'Seraph',
      art: 'https://cdn.jsdelivr.net/gh/a456pur/seraph@main/images/thumbnails/supermariobros.jpg',
      tag: 'jsdelivr \u00b7 games folder',
      desc: 'The Seraph shelf \u2014 501 games, each one a folder in the repo, every cover pulled from images/thumbnails. Read straight from its own catalog page.',
      loader: 'seraph',
      catalog: 'https://cdn.jsdelivr.net/gh/a456pur/seraph@main/games/index.html',
      base: 'https://cdn.jsdelivr.net/gh/a456pur/seraph@main/games/',
      covers: 'https://cdn.jsdelivr.net/gh/a456pur/seraph@main/images/thumbnails/'
    },    {
      id: 'legoshi',
      name: 'Legoshi\u2019s Collection',
      tag: 'github \u00b7 singlefile',
      desc: 'Legoshi\u2019s own shelf \u2014 five single-file builds from orion222222/games. Two stream from the repo; three are 200 MB+ release builds pulled through a mirror and framed locally.',
      loader: 'list',
      games: [
        {
          id: 'suzy-says',
          name: 'Suzy Says',
          desc: '25 MB single-file build, stored in the repo.',
          size: '25 MB',
          // Construct export: its renderer detection needs a real document URL,
          // so it is framed from the mirror that serves it as text/html rather
          // than through the blob save bridge. #webgl skips a dead WebGPU start.
          url: 'https://raw.githack.com/orion222222/games/main/games/suzy-says/suzy-says.html',
          alt: 'https://raw.githubusercontent.com/orion222222/games/main/games/suzy-says/suzy-says.html',
          raw: true,
          hash: 'webgl',
        },
        {
          id: 'lucky-strike-casino',
          name: 'Lucky Strike Casino',
          desc: '8 MB single-file port. Plays in-frame once its itch.io guard is dropped.',
          size: '8 MB',
          url: 'https://cdn.jsdelivr.net/gh/orion222222/games@main/games/lucky-strike-casino/lucky-strike-casino.html',
          // the port's only itch hook is one tag that bounces any frame not on
          // *.itch.io to embed-hotlink; cutting it leaves the game itself intact
          strip: ['<script[^>]*static\\.itch\\.io\\/htmlgame\\.js[^>]*>\\s*<\\/script>'],
        },
        {
          id: 'casualties-unknown',
          name: 'Casualties Unknown',
          desc: '306 MB standalone build, served from the v1 release.',
          note: 'Lighting is broken in this build.',
          size: '306 MB',
          asset: 'https://github.com/orion222222/games/releases/download/v1/CasualtiesUnknown-Standalone.html',
          file: 'CasualtiesUnknown-Standalone.html',
          download: 'https://github.com/orion222222/games/releases/tag/v1',
        },
        {
          id: 'scritchy-scratchy',
          name: 'ScritchyScratchy',
          desc: '211 MB single-file build from the scritchy-v1 release.',
          size: '211 MB',
          asset: 'https://github.com/orion222222/games/releases/download/scritchy-v1/scritchy-scratchy.html',
          file: 'scritchy-scratchy.html',
          download: 'https://github.com/orion222222/games/releases/tag/scritchy-v1',
        },
        {
          id: 'tcg-card-shop-simulator',
          name: 'TCG Card Shop Simulator',
          desc: 'MILKDUD\u2019s 1.6 GB port, from the tcg-v1 release.',
          note: 'Largest build here \u2014 give the mirror a minute.',
          size: '1.6 GB',
          asset: 'https://github.com/orion222222/games/releases/download/tcg-v1/tcg-card-shop-simulator.html',
          file: 'tcg-card-shop-simulator.html',
          download: 'https://github.com/orion222222/games/releases/tag/tcg-v1',
        }
      ]
    },    {
      id: '3kh0',
      name: '3kh0',
      art: 'https://cdn.jsdelivr.net/gh/3kh0/3kh0-lite@main/projects/slope/slope4.jpeg',
      tag: 'jsdelivr \u00b7 games.json',
      desc: 'The 3kh0 shelf \u2014 143 games with their own artwork, read from the site\u2019s config/games.json. Folder-per-game builds, played straight off the CDN.',
      loader: 'threekh0',
      manifest: 'https://cdn.jsdelivr.net/gh/3kh0/3kh0-lite@main/config/games.json',
      base: 'https://cdn.jsdelivr.net/gh/3kh0/3kh0-lite@main/'
    },    {
      id: 'st4tue',
      name: 'St4tue\u2019s Collection',
      tag: 'github \u00b7 singlefile',
      desc: 'St4tue\u2019s own shelf \u2014 three single-file ports from orion222222/ports. Each build carries its own CDN base, so the games stream from the repos holding their assets.',
      loader: 'list',
      games: [
        {
          id: 'boil-noodles',
          name: 'Boil Noodles at Night',
          desc: 'Unity WebGL build, five Build parts totalling 31 MB, based at SomeRandomFella/portsandrips.',
          url: 'https://cdn.jsdelivr.net/gh/orion222222/ports@add-game-2/games/1'
        },
        {
          id: 'rocket-league',
          name: 'Rocket League',
          desc: 'Unofficial web port \u2014 60 MB of gzipped wasm chunks from Ale7208/Rocket-Leage-Webport.',
          url: 'https://cdn.jsdelivr.net/gh/orion222222/ports@add-game-2/games/2'
        },
        {
          id: 'beach-buggy-racing',
          name: 'Beach Buggy Racing',
          desc: 'Unity web port \u2014 twelve 16 MB wasm chunks from Ale7208/Beach-Buggy-Racing-Webport.',
          url: 'https://cdn.jsdelivr.net/gh/orion222222/ports@add-game-2/games/3',
          // the build loads assets/game.js relatively, and the file lives two
          // folders away from the repo that holds it
          base: 'https://cdn.jsdelivr.net/gh/Ale7208/Beach-Buggy-Racing-Webport/'
        }
      ]
    }
  ],
  fmhy: {
    name: 'FMHY',
    desc: 'Free Media Heck Yeah — the entire wiki, mirrored inside the arcade and searchable.',
    source: 'https://github.com/fmhy/FMHY',
    pages: [
      { i: 'home', t: 'Wiki Index', e: '\u{1F3E0}' },
      { i: 'adblock', t: 'Adblocking / Privacy', e: '\u{1F4DB}' },
      { i: 'artificialintelligence', t: 'Artificial Intelligence', e: '\u{1F916}' },
      { i: 'streaming', t: 'Movies / TV / Anime', e: '\u{1F4FA}' },
      { i: 'music', t: 'Music / Podcasts / Radio', e: '\u{1F3B5}' },
      { i: 'gaming', t: 'Gaming / Emulation', e: '\u{1F3AE}' },
      { i: 'reading', t: 'Books / Comics / Manga', e: '\u{1F4D7}' },
      { i: 'downloading', t: 'Downloading', e: '\u{1F4BE}' },
      { i: 'torrenting', t: 'Torrenting', e: '\u{1F300}' },
      { i: 'educational', t: 'Educational', e: '\u{1F9E0}' },
      { i: 'mobile', t: 'Android / iOS', e: '\u{1F4F1}' },
      { i: 'linux', t: 'Linux / macOS', e: '\u{1F427}' },
      { i: 'noneng', t: 'Non-English', e: '\u{1F30F}' },
      { i: 'misc', t: 'Miscellaneous', e: '\u{1F4C2}' },
      { i: 'storage', t: 'Storage', e: '\u{1F5C4}\u{FE0F}' },
      { i: 'streamsitegrading', t: 'Stream Site Grading', e: '\u{1F4CA}' },
      { i: 'backups', t: 'Backups', e: '\u{1F512}' },
      { i: 'fmhydiscord', t: 'FMHY Discord', e: '\u{1F4AC}' }
    ],
    quick: [
      { n: 'Search FMHY', d: 'Search the entire wiki', u: 'https://redd.it/105xraz' },
      { n: 'Edit FMHY', d: 'Make changes to the wiki', u: 'https://fmhy.net/other/contributing' },
      { n: 'Selfhost FMHY', d: 'FMHY selfhosting guide', u: 'https://fmhy.net/other/selfhosting' },
      { n: 'Site Hunting Guide', d: 'Help find new sites', u: 'https://www.reddit.com/r/FREEMEDIAHECKYEAH/wiki/find-new-sites' }
    ],
    legend: [
      ['\u{1F310}', '3rd party indexes'],
      ['\u{21AA}\u{FE0F}', 'Section links'],
      ['\u{2B50}', 'Community recommendations']
    ]
  },
  tools: {
    id: 'tools',
    name: 'Tools',
    kind: 'tool',
    route: '#/tools',
    tag: 'jsdelivr · apps',
    desc: 'Emulators, a Flash player, a Windows 11 sandbox and other utilities from the Seraph app shelf.',
    loader: 'seraph',
    catalog: 'https://cdn.jsdelivr.net/gh/a456pur/seraph@main/apps/index.html',
    base: 'https://cdn.jsdelivr.net/gh/a456pur/seraph@main/apps/',
    covers: 'https://cdn.jsdelivr.net/gh/a456pur/seraph@main/images/thumbnails/'
  },
  comingSoon: [
    { id: 'nowgg', name: 'Now.gg', desc: 'Cloud Android games. Needs a launcher bridge before it ships.' },
    { id: 'dahub', name: 'Dahub', desc: 'Stash requested by the community. Waiting on a CDN map.' },
    { id: 'emulated', name: 'Emulated', desc: 'Emulator-first stash with ROM hand-off.' }
  ],
  browsers: [
    { id: 'refract', name: 'Refract', desc: 'Fast tabbed proxy. Two mirrors on hand.', urls: ['https://d2psxljgjvhk1.cloudfront.net', 'https://dolx69675hbws.cloudfront.net'] },
    { id: 'solara', name: 'Solara', desc: 'Lightweight proxy served as a single document.', urls: ['https://quizharbor.s3.amazonaws.com/index.svg'] },
    { id: 'invsi', name: 'InvsiBrowser', desc: 'Cloaked proxy that dresses itself up as a shoe store.', urls: ['https://mkmshoes.com/'] },
    { id: 'aether', name: 'Aether', desc: 'Three study-portal mirrors on Google Storage. Cycle mirrors from the rail.', urls: [
      'https://storage.googleapis.com/ti84calc/study.html',
      'https://storage.googleapis.com/aetherinstitution/study.html',
      'https://storage.googleapis.com/apushistory/study.html'
    ] }
  ]
};

/* ---------------- your own browsers ---------------- */
// Custom browsers live beside the built-ins but only in this device's storage.
const BROWSER_KEY = 'browsers';

function customBrowsers() {
  const list = store.get(BROWSER_KEY, []);
  if (!Array.isArray(list)) return [];
  return list.filter((b) => b && b.id && b.name && Array.isArray(b.urls) && b.urls.length);
}
function saveCustomBrowsers(list) { store.set(BROWSER_KEY, list); }
function allBrowsers() { return CONFIG.browsers.concat(customBrowsers()); }
function findBrowser(id) { return allBrowsers().find((b) => b.id === id) || null; }

function cleanUrl(raw) {
  const text = String(raw || '').trim();
  if (!text) return '';
  const full = /^[a-z][a-z0-9+.-]*:\/\//i.test(text) ? text : 'https://' + text;
  try {
    const url = new URL(full);
    if (url.protocol !== 'http:' && url.protocol !== 'https:') return '';
    return url.href;
  } catch (e) { return ''; }
}

function removeBrowser(id) {
  const gone = customBrowsers().find((b) => b.id === id);
  if (!gone) return;
  saveCustomBrowsers(customBrowsers().filter((b) => b.id !== id));
  if (SETTINGS.browser === id) { SETTINGS.browser = CONFIG.browsers[0].id; saveSettings(); }
  toast('REMOVED ' + gone.name.toUpperCase());
  if (currentHash().indexOf('/browse/' + id) !== -1) goHash('#/browser');
  else render();
}

function openBrowserEditor(id, onDone) {
  const list = customBrowsers();
  const editing = id ? list.find((b) => b.id === id) : null;
  openModal({
    title: editing ? 'Edit browser' : 'Add a browser',
    body: `
      <p class="hint" style="margin-top:0">Your own proxy links. They are saved in this browser only and show up wherever a browser can be picked.</p>
      <label class="edit-label" for="bw-name">Name</label>
      <div class="search-wrap" style="max-width:none">
        ${icon('globe')}
        <input id="bw-name" type="text" maxlength="40" autocomplete="off" placeholder="My proxy" value="${esc(editing ? editing.name : '')}">
      </div>
      <label class="edit-label" for="bw-url">Link</label>
      <div class="search-wrap" style="max-width:none">
        ${icon('ext')}
        <input id="bw-url" type="url" autocomplete="off" placeholder="https://my-proxy.example" value="${esc(editing ? editing.urls[0] : '')}">
      </div>
      <label class="edit-label" for="bw-desc">Note <span class="lbl-opt">optional</span></label>
      <div class="search-wrap" style="max-width:none">
        ${icon('doc')}
        <input id="bw-desc" type="text" maxlength="90" autocomplete="off" placeholder="What it is good for" value="${esc(editing ? (editing.desc || '') : '')}">
      </div>
      <p class="hint" id="bw-err" style="min-height:16px"></p>`,
    footer: `<button class="btn ghost" data-close>Cancel</button>
      <button class="btn primary" data-bw-save>${editing ? 'Save changes' : 'Add browser'}</button>`,
    onMount: (wrap) => {
      const err = $('#bw-err', wrap);
      const nameEl = $('#bw-name', wrap);
      const urlEl = $('#bw-url', wrap);
      nameEl.focus();
      const commit = () => {
        const name = nameEl.value.trim();
        const url = cleanUrl(urlEl.value);
        const desc = $('#bw-desc', wrap).value.trim();
        if (!name) { err.textContent = 'Give it a name first.'; nameEl.focus(); return; }
        if (!url) { err.textContent = 'That link does not look like a working http or https address.'; urlEl.focus(); return; }
        const clash = customBrowsers().some((b) => b.id !== (editing && editing.id) && b.name.toLowerCase() === name.toLowerCase());
        if (clash) { err.textContent = 'You already have a browser called ' + name + '.'; nameEl.focus(); return; }
        const next = customBrowsers();
        const id = editing ? editing.id : 'own-' + Date.now().toString(36) + Math.random().toString(36).slice(2, 6);
        const entry = { id, name, desc, urls: [url], custom: true };
        const at = next.findIndex((b) => b.id === id);
        if (at >= 0) next[at] = entry; else next.push(entry);
        saveCustomBrowsers(next);
        closeModal();
        toast((editing ? 'SAVED ' : 'ADDED ') + name.toUpperCase());
        if (onDone) onDone(entry.id); else render();
      };
      $('[data-bw-save]', wrap).onclick = commit;
      [nameEl, urlEl].forEach((el) => {
        el.addEventListener('keydown', (e) => { if (e.key === 'Enter') { e.preventDefault(); commit(); } });
      });
    }
  });
}

/* ---------------- storage ---------------- */
const PREFIX = 'st4.';
const store = {
  get(key, fallback) {
    try { const v = localStorage.getItem(PREFIX + key); return v === null ? fallback : JSON.parse(v); }
    catch (e) { return fallback; }
  },
  set(key, value) {
    try { localStorage.setItem(PREFIX + key, JSON.stringify(value)); return true; }
    catch (e) { return false; }
  },
  del(key) { try { localStorage.removeItem(PREFIX + key); } catch (e) {} },
  keys() {
    const out = [];
    try { for (let i = 0; i < localStorage.length; i++) { const k = localStorage.key(i); if (k && k.startsWith(PREFIX)) out.push(k); } } catch (e) {}
    return out;
  }
};

/* Clear on exit: a reload keeps sessionStorage, a closed tab does not, so the
   wipe runs on the next open instead of firing on every refresh. */
try {
  if (sessionStorage.getItem(PREFIX + 'exiting')) {
    sessionStorage.removeItem(PREFIX + 'exiting');
    localStorage.removeItem(PREFIX + 'pendingWipe');
  } else if (localStorage.getItem(PREFIX + 'pendingWipe')) {
    store.keys().forEach((k) => localStorage.removeItem(k));
  }
} catch (e) {}

// December flips the arcade to the christmas theme on its own; picking any
// theme by hand in Appearance keeps that choice instead.
const XMAS_MONTH = 11;
const isXmasSeason = () => new Date().getMonth() === XMAS_MONTH;

const DEFAULT_SETTINGS = {
  theme: 'midnight', themePicked: false, motion: 'off', scanlines: 'off', titlespeed: 'normal',
  cache: true, remember: true, browser: 'refract',
  accent: 'mono', accentCustom: '#9ad4ff',
  bg: 'art', bgImage: '', bgDim: 55,
  cursor: 'default', solid: false,
  cloak: false, hoverCloak: true, cloakPreset: 'docs', cloakCustom: '',
  gameCloak: true, hideRoute: false,
  panic: false, panicKey: 'esc2', panicDecoy: 'docs',
  clearExit: false, quiet: true,
  radius: 'soft', density: 'comfy', docklabels: 'on', glow: 'on',
  navpos: 'left', typepair: 'arcade', bg3d: 'on',
  landing: 'home', newTabGames: false, awake: false,
  forms: { suggestions: CONFIG.forms.suggestions, help: CONFIG.forms.help }
};

const TYPEPAIRS = [
  { id: 'arcade', name: 'Arcade', note: 'Grandstander + Inter' },
  { id: 'editorial', name: 'Editorial', note: 'Instrument Serif + Inter' },
  { id: 'grotesk', name: 'Grotesk', note: 'Space Grotesk + Inter' },
  { id: 'terminal', name: 'Terminal', note: 'JetBrains Mono + Inter' }
];

let SETTINGS = Object.assign({}, DEFAULT_SETTINGS, store.get('settings', {}));

// v0.1.8 parked the title wobble: existing profiles get it switched off once,
// then the Appearance toggle still works normally.
// December wears the christmas theme until someone picks a theme by hand.
if (isXmasSeason() && !SETTINGS.themePicked) SETTINGS.theme = 'xmas';

const SETTINGS_REV = 5;
if ((store.get('settingsRev', 0) || 0) < SETTINGS_REV) {
  SETTINGS.motion = 'off';
  SETTINGS.bg = 'art';
  SETTINGS.forms = Object.assign({}, SETTINGS.forms);
  ['suggestions', 'help'].forEach((k) => {
    if (!SETTINGS.forms[k]) SETTINGS.forms[k] = CONFIG.forms[k];
  });
  store.set('settingsRev', SETTINGS_REV);
  saveSettings();
}
SETTINGS.forms = Object.assign({}, DEFAULT_SETTINGS.forms, SETTINGS.forms || {});

function saveSettings() { store.set('settings', SETTINGS); }

/* ---------------- appearance helpers ---------------- */
const ACCENTS = [
  { id: 'mono', name: 'Mono', color: '' },
  { id: 'ice', name: 'Ice', color: '#9ad4ff' },
  { id: 'mint', name: 'Mint', color: '#9df0c4' },
  { id: 'amber', name: 'Amber', color: '#ffd08a' },
  { id: 'rose', name: 'Rose', color: '#ffb0c8' },
  { id: 'violet', name: 'Violet', color: '#c6b3ff' },
  { id: 'lime', name: 'Lime', color: '#cdf58a' }
];
const BG_MODES = [
  { id: 'art', name: 'Game art' },
  { id: 'drift', name: 'Pixel drift' },
  { id: 'grid', name: 'Grid' },
  { id: 'image', name: 'Image' },
  { id: 'none', name: 'None' }
];
const hexToRgba = (hex, a) => {
  const h = String(hex || '').replace('#', '');
  const v = h.length === 3 ? h.split('').map((c) => c + c).join('') : h;
  const n = parseInt(v, 16);
  if (!Number.isFinite(n)) return 'rgba(255,255,255,' + a + ')';
  return 'rgba(' + ((n >> 16) & 255) + ',' + ((n >> 8) & 255) + ',' + (n & 255) + ',' + a + ')';
};
const accentValue = () => {
  if (SETTINGS.accent === 'custom') return SETTINGS.accentCustom || '';
  const found = ACCENTS.find((a) => a.id === SETTINGS.accent);
  return found ? found.color : '';
};

/* ---------------- school titles & opaque game links ---------------- */
// A game page wears a school-ish name: the tab strip and the address bar stay
// plausible, the game's own name never leaves the page.
const SCHOOL_TITLES = [
  'Chapter 4 Review', 'Cell Division — Notes', 'Lab Report Draft', 'Reading Response #2',
  'Unit 5 Vocabulary', 'Algebra II — Practice Set', 'Essay Outline', 'Chemistry Worksheet',
  'History Timeline', 'Study Guide — Midterm', 'Physics Problem Set', 'Poetry Analysis',
  'Biology Flashcards', 'Grammar Exercises', 'Map Skills Worksheet', 'Book Notes Ch. 3',
  'Independent Reading Log', 'Geometry Warm-Up'
];
const hashStr = (str) => {
  let h = 2166136261;
  const t = String(str);
  for (let i = 0; i < t.length; i++) { h ^= t.charCodeAt(i); h = Math.imul(h, 16777619); }
  return h >>> 0;
};
const schoolName = (seed) => SCHOOL_TITLES[hashStr(seed) % SCHOOL_TITLES.length];
const schoolTabTitle = (seed) => schoolName(seed) + ' - Google Docs';
const onGameRoute = () => {
  const root = currentHash().replace(/^#\/?/, '').split('?')[0].split('/')[0];
  return root === 'play' || root === 'p';
};
const hideRoutes = () => !!(SETTINGS.cloak || SETTINGS.hideRoute);
const routeMap = () => {
  const m = store.get('route.map', {});
  return m && typeof m === 'object' && !Array.isArray(m) ? m : {};
};
function gameToken(stashId, gid) {
  const key = stashId + '/' + gid;
  const map = routeMap();
  for (const tok of Object.keys(map)) if (map[tok] === key) return tok;
  let tok = hashStr(key).toString(36);
  let n = 1;
  while (map[tok] && map[tok] !== key) tok = hashStr(key).toString(36) + (n++).toString(36);
  map[tok] = key;
  const keys = Object.keys(map);
  if (keys.length > 500) keys.slice(0, keys.length - 500).forEach((k) => delete map[k]);
  store.set('route.map', map);
  return tok;
}
function gameHref(stashId, gid, extra) {
  const tail = extra ? '?' + extra : '';
  if (!hideRoutes()) return '#/play/' + encodeURIComponent(stashId) + '/' + encodeURIComponent(gid) + tail;
  return '#/p/' + gameToken(stashId, gid) + tail;
}

/* ---------------- cloak ---------------- */
// Real tab icons, not look-alikes: each one is the artwork the site actually
// serves as its favicon, inlined at 32px so the disguise needs no network.
const CLOAKS = [
  { id: 'docs', name: 'Google Docs', title: 'Untitled document - Google Docs' },
  { id: 'classroom', name: 'Classroom', title: 'Home - Classroom' },
  { id: 'drive', name: 'Google Drive', title: 'My Drive - Google Drive' },
  { id: 'khan', name: 'Khan Academy', title: 'Khan Academy | Free Online Courses, Lessons & Practice' },
  { id: 'google', name: 'Google', title: 'Google' },
  { id: 'newtab', name: 'New Tab', title: 'New Tab' },
  { id: 'custom', name: 'Custom', title: '' }
];
const ARCADE_ICON_EL = document.querySelector('link[rel="icon"]');
const ARCADE_ICON = (ARCADE_ICON_EL || {}).href || '';
const ARCADE_ICON_SIZES = ARCADE_ICON_EL ? ARCADE_ICON_EL.getAttribute('sizes') : null;
const CLOAK_ICONS = {
  docs: 'data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAACAAAAAgCAYAAABzenr0AAAB6klEQVR42u2XO27bQBCG/392+RLzgu/gKrfwHVyoS5VTyJV1iDgI4M4pdIYwZeoYSOUqN0iRmDK5u5OCEmDEFG3xISCApyOI2fnn8ZGzBICT5a9Tk+QLX929BWAwrXkTJz/83Z9lsXiz4sny9pTWfCbFBLdWgJw2vqrYlKrBq/NzIcM5KcbXpZ8+OACQvi49KYYM51ahx1qvlRSDAxkpJtRrBXFsAQp25D1WObRdBQHQdjm6MI4AI7vf7RRAAC9TDi+DAmWl7VVoE8BN5i8y4vJ9illMaI92bH1uK8W7j2v8LhVWHrajswJZTGTJMAGP+e4WQCBP2HsYtz55wk64batyAlWt+PS1QmSHjUDtmrPIdhpajxcClQMuigqqQ5lvhlnYowWvM073HXjqED5j+Izhf4fhg5ITeHUoDMlG/H0RCsCHqTHcRKydonL77VWjYOgUsASuvtW4+FLhKOeTd4lRMHQBsAJEBnvPzCgYRpuNJ4lGENAHw6DN8H3/6ZHGzfOgCmwx/FBU3X+SfyyJiCzmcAHbFhzl3AcCBN0v+04BeITfsUwADdCha0evG5oCGoTgjUTNXe1wsYOXKCXBG1GVM9XgTZT1oLhfeBNlRjV4VTmTYjFbqSvnFFwDPEDXGSi4VlfOi8Vs9ReacvaIREikpwAAAABJRU5ErkJggg==',
  classroom: 'data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAACAAAAAgCAYAAABzenr0AAAFMklEQVR42s2X26tVVRTGf2Ouyz5nX87NczqiaVRqpgZCUkoGBiHac1k9dnso/4P+BiEIe4gKeujJlwhMTocwg6zoahRWgpqokR5Pnts+++x1maOHtfZel7M39iDoggV7zDH3GmN+8xvfmBPu8COdH3oMhwnkFLDvNgY4VbL3AcygcoiYu+ERVQSU5S+2v2ZM+HRsVTO37eCT2bZk5/3aGdPcF1I7neoaKzaS6fozs++rVXFF0KWTm1+pjQbv0orBWOjmoMlbtrsBtRhQS/7uf3N2DDTMc62poUhk/kMXgLi5n8DES00bzEeem8Tr/RFdlUAPW0tzVVEEI5YRpx01nNiP49YBIEnAqlqsdZbVdV+c2+fOWR8XxXaCqubS0Z72rXyhCqMSMDU+RUPbjlVRADfbb0UVFvFYwMPt7J7m15ILlA+yyi76AEIEJ+frPG5GJgEURxWH5JVuwF6r7ZWQ5liSH0nG3C5pVyWQoWBza1ItBs/TUBCMSBfyzvwCVXMFpYXa6JlAbrJqicsZF0iDBzakGbVRVQbdCr5xC/CXn37jSQJWU7Jq3+CZdAorNmR9dYw3th0EhaNnT3ClOdtNohxY+obvwYE8aJpDJLIxRgxGwIjw1u6X2XvvDgA2Da3l0MkjaFJRxBrjiMkh2guPpAuYskO7PEhTU4sgTFZHqboV2jZi2K+ybWQDrVaL5dYy20Y3MOxXCWxE1fVZWx1FRPpsSHHM9HSk24EmK9oyuo7HJjezc+J+al6F68vzHLt4msHKINVKlWPnT3O9tUDNrfDoxIM8PrmFrSPriQtLL6WjNr8FuR1XLZWXUPcGMGKouhU8cfEchze//4hPLn2HqvLt9XNUXA/fcal6FRwx1L1BhKRKJAd5fw6opJJZLhnl19lLLAQtZlcWudqcZcivsmviPuruAAC7JjZxdu4yV5qz/DRzgTUDDS4uXENRDKYEe0eqpZcOUJCTSC0igiOG6615muEKLzzwJIe3HWTz0DoG/SSBVtDi3MLfHD17gs+v/kKsFs+4CO2UkJLKmt5KBzL4Y7VU3QrbxzYyVmkQ2Ig9Ew/x+tYDxDamFQfMrywC4Ihhx8hG3tt7mHd+P8HXM3/iicONlUV++/cvlsM2iJag1TwJcwKaki+yls3D61hfG8eIIbQxT9yzFTyDYwx1v8bwQIPhgQZ1v4ZjDHiGvZMPE9oII4YN9XG2jKwn0hjR3proZmNa4ICIcDNowsI1rFraNmT66hkuLd2gHQeISKIcuU7oOz5/zF3m2vIcc6aJiDDXbiZk7CFqfTlg1eIjXJj/B9uVX/hx5jyRjUGyLkmnXwhYq7jGUDFedzNNyqGwTMQiCW2hDDtTHDE4It0VNhy30C/KnzNiULXZOQKw1hJrvKpLlhDI3LJKtYqqqFqWriR8EIc0o5VU0DvzFd+41Dy/c/hEstR6V0GIEKbTbOG8WRST7NQmBDbivtoEu9dsIYgjRLLgl5ozfHPjHDg+IVEfBNJzpaAMSxuLxev0d1mt4PmPOCLcjJZ4auwR3t7zElG4hCuGSC1upc6nF77i55kfqJshGtrOlmA1S8CIFUTiKmF0fGwavWUX1wIMiuIGXzJz/AhxoGnSSfY7NeLMeBvHT9halyACDEkRpQhEfIbL840qgw3T/h/HCV0lKGChtog2BY0ynAwgRmBQwVGweDhgLFPdi4kIevPj6que0f2hoqbv8cH2zMmiSaC0PG2YTVVsirbi+BbPKDZmeuhZPlDt06Hu+OX0tt9IczfTu+5y+h/HDzMK5tyc8wAAAABJRU5ErkJggg==',
  drive: 'data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAACAAAAAgCAYAAABzenr0AAADyElEQVR42u2XXWhcRRTH/2dmdu/N7mY/4m53Exs3haBBI4S2kUQDZgPiB6UWTb8M0pJHpWqgn9KHFi2JvqQvSguKWIINjVXEQq2NbKDVPjQWwRSLruDDtl1I0CSuzWZ37h0fyq6Jezf3JvFB0PM2M2fO/M7MOWdmgP+60HInRI882kwww1ZjhqL05NErqeXYE04VN3z0fNNc9s47v976rauSDieFbz4JnG8PzfRSAhkndpkTpc4PduvE8LnH73lcuCszdwRm0er/42lpiBGnjjkC+F3PvgqgEQAPxYIFy60khbfv/yVXZJGjvOcfAWg9szVGpA4X25pHc+levUyvJzaFei1fGlCgAZWEvmoA0zT7AfgW9gWjAdCC8PULif3xm3+fulaa4sCqANYPP9dGwO6y7XYL+ELVpfbr8bTpF7LcgMLBuaTesGIADhqsNOaPVM9zwfGAZw47Y1OV1HRuGP0rAmgd7u5RQFvFAkKk1dQGJ95/MPUjo8p2CGpH4aLoWBbAQ2e2+hSpAbvz07x6Kq7Pzzood4MqaV1zLAE8hjoAhbU2ZnMmY/ug0Ocg2zYWDNcuRwBtp7c0KFJ7HdTw49e2jaRcT8jLCjRsr6/eVEkEbQEksX7ANn8zdxg7Vmy4eGEfgJzNnJhVWi4C2Hi6uxOgHXbeKMLB69tGsiXvEkiDYBszUNibS2qNlgCdyU4BUoMOznP82+1nPyyrDUy+BSBtd/lxwxi0BMhmanYBaLGtjFB7LM84gRzBPnYAbCpcFE8ueg+0fLolKObZTwCFbbZwaHzn2ReXUimMiksAOmwi8oZg8mFKQDIA4Hn+rO3iQI4b6pDtMZvU5yAWmqS8W5wEAMz88Mw6MJpSpssagudv11RFrnjnu97oOnZqSdtPXQV6jYFzm2eHNijJai28L5DLSBtKNAA/3wXI3nrkKpGquAMu4aqtrqvfBMDt5I4fQt/MY99/HfDKrKU5AOtMrsZLQZipm7oA4EYlg2uCNXmniwNAnmuBz+IvmEsUsdHYl+MTf2XBkYQEma9ZKXs1HX6P1/HiRTl/XzcynnuthqTBVV9ZGt4+0XIBwBeLSQnRUBgrkQK52KnGly1uUfVe0fuySsg52wOg9LII+HzQ3G6sVK6F2zERWr+wa1pIeahiKU6/25wiqOMAwBjDmtA9+dV+PE427Z8ziBfz73Bo7LvpJS+jAhdHAbocDYZvcmLu1QJMVkWrzsW3pwH6OGL4Tjr6GUVeuu5rrqt/hcDaFVv8IF3210up6Uhu8qvhS70naGxM4n/5t8mfPpojYNWO/NEAAAAASUVORK5CYII=',
  khan: 'data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAACAAAAAgCAYAAABzenr0AAADsUlEQVR42s2XX0zbVRTHP7ctLaSF0g4osAegjkE2BScZyoIPe5hUBwMXpw9LTHzQxC2BZTPBzETj4pYwswVINrMnEzN8UBPpWBSyTHhAxroskRkXZHOMTElXO9rKH2nX9vowaej6/2dNdt5+59x7zveee+75na9AiYyOaliaOoCUXQAI0Yeh/iw7dwYzdSUyDm7v3QX0gtzymKubwCHaD136fwBcPGslHDiFlB3JPYpBVNojtB64kx0AI1/o8S8cBY4gpS69Ywk/cAqd+QQtby4rBzDUvx8Z6kGyUVGtCP5AqLtp6xzIDMDFvgZCsh/kDrIiYgK16KS163pyACOfleD3n0DKtwAV2ZUwQnyOTneUlnddsQDsvbtAfg0YU3kq1Og4ubWZVov10U0579B9cxxv0J8OEB+IfWuvRbMuF+eQqYOrEQw3ddBYWBrRvV3xNHUFRTSPf0UImcqFEcE5wEpUmqWsSge+raQiKviaPG8qxVZSkd5lrIuV8T3X5psV2RJJxgCmFxcU2bIGYNg1h8PrjNE7vE6GXXMZA9DEUw5ub6OuoIhby17szt/4Zv4WrsDfAISQ2K4Mxn0F6wuwWJvHa+XVtJda2aw3ceMvNx3XhtIDkKfWUKU3UqU38lJJBSe3vEjP7Wt8evs6q+EQ3qCfd6YuA5dj9uaq1Lz3VAPvV29Hr8mJ6GeWPelnwP3vaddEr8nhWO0OWi1W2q7aI9l4XIq1eVxo3MML5rIY24PAavo18Mvig7iLG02l/Nj8BqYcXdzmNN78etzgyXzGBfCD+17CotlkKOTL516O+Ymcb7Cx2WBKuC+Rz7gAJj1OJhbmEzcjSyX7yqsj33vLNrHbkriPTSzMM+lxZvYMP5lxJH0+H9c0RbJwrKYp6drjSXwlBPC96y6jSa6iNt/MNmMx9QVFbC3YkHDdmPse37nuKmtErzqG+MnnSmjfbanilSSpn/L9SYdjSHkn9AUD2CYH+XUpfoutMZip0ccvvJklDy2T3+ILBtIEIMRsvAX3/StsGxvgw+kJloMPo2xlOj1lufoo3UrwIR9NX+HZsfPc968kmhlnFQ0kG3P1HKysx2ap5Jn8IvzhEAA6lZqfF92MuOY4MzvF76tLaQ8kikcyAWzQ5ka6XMoxJOVI9kQMpdFTi+BC336gB2S5wsDzQDd7ugYQQionJgHPB0h5OCNiIsRptKbj/42YxFAz/2kk7SnIiB2V7nD2qNkTQ05j6PmNg8hw5yMvqn4MdWeU0PN/APllXSonTc5cAAAAAElFTkSuQmCC',
  google: 'data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAACAAAAAgCAYAAABzenr0AAAE0klEQVR42r1XWWzUZRD/zfyXbrvb7aachYLiWijlsBxGDompNCiCGowPaDQRYx9QjDZBE9CQgAEUCQ+NxihKiAYPEmOMhoYjeJEiUAwUQiOBLiChdCmUlnaPdne+8YFt9yzdheo8fZnv+M3MNychQzLGFAB4UlUXACgH4AHgim7fBHAeQAMRHQCwm5lvYjDIGFMqIjtEJKgZkogERGS7MWbCHQOrqkNEtopIRO+QRCQsIluMMXnZaj1RRE7rIJGInDTGlKTDojTgM1V1LzMPT96TK5fR/es+hI8fQ+SiF6ajHVAFF7hh3etBTvlM2CsXwSoel06pVmZ+jIhO9CuAMWaiqtYlg0tLM/zbPkL3wV8A1dubjwj2hyvgXPEmrKIxKUIQ0TxmPpcigDHGqapHmXly/KXQ/lp01WyGhoJZfSPlOeBa9S7sFQuThThFRLOZOQgAHOd07yWDB777Ep2b12UNDgAaDKCn/s8UPjNPU9X1CRYwxpSq6mlmtuI179y8Lu3jNk8Jch6aB2t0MUAEab6MnvpDiDSd7TuTu+QZuKpXA0Tp/CFCRGXMfI4AQER2MPPyeGe7UfU8tDuUcNEaXYz86tXImTU7rWA9xw6jc+tG2OdXIH/lqoEibbtlWVWkqm5jTAsz5/Zu+mveQODnwwkXhpRNhXtTDcjlur3pA36Qw5lJqAeIqIhVdUk8uAa9sJdtg/3B1ti/DR2Ggg1bBwQHkBF41BccABZzNLfHNPDtAiwDx8LLcC69AMpROF9ZCXYXYrBJVRfYooUlxmz7rW+dU9YOW3E+cioX4T+iclu0qsUE8DcmOt6EOYDN1u8LlZv8GaOtXWpHxeSEtzwcV1JvUbg1KaGUDJq6ze0pWdTN+B+pJ5KaxjnaTMTF24iksDo7aAI47SlJqcMW7WSG9Zk8fwq0zdd3oqW9ESNNBEM4vR8ceCd92J1vNaj6PDGFj3KnCOBlAA0Jf174aN96T/dYPNfsQe2F37PW9miTpPAmjraSWQ0c7eFiAoxahjBs2NL1ANZ3zkQIFj459Q2uh9ozBu8KKb4/Ek7g3TOcUZRkASI6wAB2G2OCMa8fj8+ca/BDaHzfwbZQB6r/2ISOns4BwcMCbPixG23+RId7otyWLhXXcrR7/TZ+c9m0FXDYchMu/H3Dixf3vo2DzX/1C362/SJe3b0L9d6eBP5QJ+GpGSk+9DURdfWW4wmq2sgc87Q9Fw9i7eGatEDjC4oxt2gGxuUXgYhwNXgdx682ouHaGSgUVqgEDt/roMit9L3+2VzML7XitQ9Hy3FT36eIyBZmfiseaOeZn1Bz4qs7CjkSF/J8r+HlWeVY/khOsvk/sCxrTUJLpqoOY8wRZp4af3jfP3XYWP8pApHsuiKLLFSVvYCqaU8ngzcw8xwiCqVrSktU9RAzJ2SjlsA1fNywE/sv1cEM1JQCmDVyCqqnv4RJhZ5kcB8zzyMib79tuapON8bsSxYCAK74W7H/Uh3qfafQ1HEJN7o7oAq47S7c6xqD6SMmoXLsXJQW3peuAfER0ePM3JBJt1IiIicHcTA5oaqebKejPBH5UETCdwHcIyLvq2ru3QynJSLyhYj4swD2i8g2Y8z9A0ZLFoK4ACxOGs/dvVUNgLd3PCeiWiLqyuTdfwHdyH6Xk0c2BQAAAABJRU5ErkJggg==',
  // a tab with no favicon of its own falls back to the browser's grey page glyph
  newtab: "data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 16 16'%3E%3Ccircle cx='8' cy='8' r='6.1' fill='none' stroke='%239aa0a6' stroke-width='1.3'/%3E%3Cellipse cx='8' cy='8' rx='2.6' ry='6.1' fill='none' stroke='%239aa0a6' stroke-width='1.3'/%3E%3Cpath d='M1.9 8h12.2M3.1 4.7h9.8M3.1 11.3h9.8' stroke='%239aa0a6' stroke-width='1.3'/%3E%3C/svg%3E"
};
function setFavicon(href) {
  let link = ARCADE_ICON_EL || document.querySelector('link[rel="icon"]');
  if (!link) { link = document.createElement('link'); link.rel = 'icon'; document.head.appendChild(link); }
  if (!href || link.href === href) return;
  link.href = href;
  // the declared type and size have to follow the href, or the browser scales badly
  const mime = /^data:([^;,]+)/.exec(href);
  if (mime) link.type = mime[1];
  else link.removeAttribute('type');
  const sizes = href === ARCADE_ICON ? ARCADE_ICON_SIZES : '32x32';
  if (sizes) link.setAttribute('sizes', sizes);
  else link.removeAttribute('sizes');
}
function cloakTitle() {
  if (SETTINGS.gameCloak && onGameRoute()) {
    const seg = currentHash().replace(/^#\/?/, '').split('?')[0].split('/');
    return schoolTabTitle(seg.slice(1).join('/') || 'game');
  }
  if (!SETTINGS.cloak) return 'Fluxus';
  if (SETTINGS.cloakPreset === 'custom') return (SETTINGS.cloakCustom || '').trim() || 'Untitled document - Google Docs';
  const found = CLOAKS.find((c) => c.id === SETTINGS.cloakPreset);
  return found ? found.title : 'Untitled document - Google Docs';
}
// Tabs get the real characters: the browser's own UI font has them even when the
// page fonts do not.
const tabTitle = (t) => String(t).replace(/[aA]/g, '\u20B3').replace(/[uU]/g, '\u24E4');

function applyCloak() {
  if (panicOn) return;
  const disguised = !!(SETTINGS.cloak || (SETTINGS.gameCloak && onGameRoute()));
  document.title = disguised ? cloakTitle() : tabTitle('Fluxus');
  // a disguised tab wears the matching icon, not just the matching name
  const icon = SETTINGS.cloak ? (CLOAK_ICONS[SETTINGS.cloakPreset] || CLOAK_ICONS.docs)
    : (disguised ? CLOAK_ICONS.docs : '');
  setFavicon(icon || ARCADE_ICON);
  cloakTitles();
  watchTitles(hideHover());
  if (!hideHover()) $$('[data-cloak-href]').forEach((a) => uncloakLink(a));
}

/* ---------------- cloak: what a hover gives away ---------------- */
// Tooltips and the status-bar preview are the two places the browser paints a
// name the page did not choose, so both get dressed while the cloak is on.
const NO_TOOLTIP = new Set(['IFRAME', 'EMBED', 'OBJECT']);
const hideHover = () => !!(SETTINGS.cloak || SETTINGS.hoverCloak);

function cloakTitles() {
  if (hideHover()) {
    $$('[title]').forEach((el) => {
      if (NO_TOOLTIP.has(el.nodeName)) return;
      el.dataset.realTitle = el.getAttribute('title');
      el.removeAttribute('title');
    });
    return;
  }
  $$('[data-real-title]').forEach((el) => {
    el.setAttribute('title', el.dataset.realTitle);
    delete el.dataset.realTitle;
  });
}

// Renders hand out fresh tooltips long after the cloak went on, so watch the
// attribute instead of trusting a single sweep.
const titleWatcher = new MutationObserver((records) => {
  if (!hideHover()) return;
  records.forEach((rec) => {
    const el = rec.target;
    if (!el || el.nodeType !== 1 || !el.hasAttribute('title')) return;
    if (NO_TOOLTIP.has(el.nodeName)) return;
    el.dataset.realTitle = el.getAttribute('title');
    el.removeAttribute('title');
  });
});
function watchTitles(on) {
  titleWatcher.disconnect();
  if (on) titleWatcher.observe(document.documentElement, { attributes: true, attributeFilter: ['title'], subtree: true });
}

function cloakLink(node) {
  const a = node && node.closest ? node.closest('a[href]') : null;
  if (!a || !hideHover() || a.dataset.cloakHref) return;
  const href = a.getAttribute('href') || '';
  if (!href || href === '#') return;
  a.dataset.cloakHref = href;
  a.setAttribute('href', '#');
}

function uncloakLink(node) {
  const a = node && node.closest ? node.closest('a[data-cloak-href]') : null;
  if (!a) return;
  a.setAttribute('href', a.dataset.cloakHref);
  delete a.dataset.cloakHref;
}

// The href comes back on mousedown / focus, before the browser acts on the
// click, so ctrl-click, middle-click and Enter all still work.
document.addEventListener('mouseover', (e) => cloakLink(e.target), true);
document.addEventListener('mouseout', (e) => {
  const a = e.target.closest ? e.target.closest('a[data-cloak-href]') : null;
  if (!a || (e.relatedTarget && a.contains(e.relatedTarget))) return;
  uncloakLink(a);
}, true);
document.addEventListener('mousedown', (e) => uncloakLink(e.target), true);
document.addEventListener('focusin', (e) => uncloakLink(e.target), true);
document.addEventListener('click', (e) => uncloakLink(e.target), true);

/* ---------------- panic ---------------- */
const PANIC_KEYS = [
  { id: 'esc2', name: 'Esc Esc' },
  { id: 'shift2', name: 'Shift Shift' },
  { id: 'ctrlshiftx', name: 'Ctrl+Shift+X' }
];
const PANIC_DECOYS = [
  { id: 'docs', name: 'Blank doc' },
  { id: 'classroom', name: 'Classroom' },
  { id: 'blank', name: 'Blank page' }
];
let panicOn = false;
let lastEsc = 0;
let lastShift = 0;
const PANIC_HTML = {
  docs: `
    <div class="pn-bar">
      <div class="pn-logo">&#9636; <span>Docs</span></div>
      <div class="pn-menu"><span>File</span><span>Edit</span><span>View</span><span>Insert</span><span>Format</span><span>Tools</span><span>Help</span></div>
    </div>
    <div class="pn-doc">
      <h1 class="pn-title">Untitled document</h1>
      <p class="pn-line" style="width:92%"></p>
      <p class="pn-line" style="width:78%"></p>
      <p class="pn-line" style="width:86%"></p>
      <p class="pn-line" style="width:64%"></p>
      <p class="pn-line" style="width:88%"></p>
      <p class="pn-line" style="width:41%"></p>
      <span class="pn-caret"></span>
    </div>`,
  classroom: `
    <div class="pn-bar">
      <div class="pn-logo">&#9633; <span>Classroom</span></div>
      <div class="pn-menu"><span>Classes</span><span>Calendar</span><span>To review</span></div>
    </div>
    <div class="pn-class">
      <h1>Classes</h1>
      <div class="pn-cards">
        <div class="pn-card"><div class="top"></div><div class="body">English 11<div class="sub">Period 2</div></div></div>
        <div class="pn-card"><div class="top" style="background:#fce8e6"></div><div class="body">Algebra II<div class="sub">Period 4</div></div></div>
        <div class="pn-card"><div class="top" style="background:#e6f4ea"></div><div class="body">US History<div class="sub">Period 6</div></div></div>
      </div>
    </div>`,
  blank: `<div class="pn-blank"></div>`
};
function panicHotkey(e) {
  if (e.repeat) return false;
  const key = SETTINGS.panicKey || 'esc2';
  const now = Date.now();
  if (key === 'ctrlshiftx') return !!(e.ctrlKey && e.shiftKey && String(e.key).toLowerCase() === 'x');
  if (key === 'shift2') {
    if (e.key !== 'Shift') return false;
    const hit = now - lastShift < 700;
    lastShift = now;
    return hit;
  }
  if (e.key !== 'Escape') return false;
  const hit = now - lastEsc < 700;
  lastEsc = now;
  return hit;
}
function setPanic(on) {
  const el = $('#panic');
  if (!el) return;
  panicOn = !!on;
  if (panicOn) {
    const kind = PANIC_HTML[SETTINGS.panicDecoy] ? SETTINGS.panicDecoy : 'docs';
    el.innerHTML = PANIC_HTML[kind];
    el.hidden = false;
    document.title = kind === 'classroom' ? 'Home - Classroom' : kind === 'blank' ? 'New Tab' : 'Untitled document - Google Docs';
    setFavicon(kind === 'classroom' ? CLOAK_ICONS.classroom : kind === 'blank' ? CLOAK_ICONS.newtab : CLOAK_ICONS.docs);
    if (document.activeElement && document.activeElement.blur) document.activeElement.blur();
  } else {
    el.hidden = true;
    el.innerHTML = '';
    applyCloak();
  }
}

function applySettings() {
  const root = document.documentElement;
  root.dataset.theme = SETTINGS.theme;
  root.dataset.motion = SETTINGS.motion;
  root.dataset.scanlines = SETTINGS.scanlines;
  root.dataset.cursor = SETTINGS.cursor === 'pixel' ? 'pixel' : 'default';
  root.dataset.solid = SETTINGS.solid ? 'on' : 'off';
  root.dataset.bg = BG_MODES.some((m) => m.id === SETTINGS.bg) ? SETTINGS.bg : 'art';
  root.dataset.radius = SETTINGS.radius || 'soft';
  root.dataset.density = SETTINGS.density || 'comfy';
  root.dataset.docklabels = SETTINGS.docklabels || 'on';
  root.dataset.glow = SETTINGS.glow || 'on';
  root.dataset.navpos = SETTINGS.navpos === 'bottom' ? 'bottom' : 'left';
  root.dataset.bg3d = SETTINGS.bg3d === 'off' ? 'off' : 'on';
  root.dataset.type = TYPEPAIRS.some((t) => t.id === SETTINGS.typepair) ? SETTINGS.typepair : 'arcade';
  renderBgArt();

  const accent = accentValue();
  if (accent) {
    root.style.setProperty('--accent', accent);
    root.style.setProperty('--accent-glow', hexToRgba(accent, 0.42));
  } else {
    root.style.removeProperty('--accent');
    root.style.removeProperty('--accent-glow');
  }

  const layer = $('#bgImage');
  if (layer) {
    const on = SETTINGS.bg === 'image' && SETTINGS.bgImage;
    layer.style.backgroundImage = on ? 'url("' + SETTINGS.bgImage + '")' : 'none';
    const dim = Math.min(95, Math.max(0, Number(SETTINGS.bgDim) || 0));
    layer.style.setProperty('--bgdim', String(dim / 100));
    root.style.setProperty('--bgdim-raw', String(dim));
  }

  if (SETTINGS.motion === 'off') {
    const t = $('.title');
    if (t) { if (t._raf) cancelAnimationFrame(t._raf); t._raf = 0; t.style.transform = ''; }
  } else if ($('.title')) startTitleDrift();
  applyCloak();
  syncWake();
  syncSnow();
}

/* ---------------- keep the screen awake while playing ---------------- */
let wakeLock = null;
async function syncWake() {
  const want = !!SETTINGS.awake && onGameRoute();
  try {
    if (want && !wakeLock && navigator.wakeLock && document.visibilityState === 'visible') {
      wakeLock = await navigator.wakeLock.request('screen');
      wakeLock.addEventListener('release', () => { wakeLock = null; });
    } else if (!want && wakeLock) {
      await wakeLock.release();
      wakeLock = null;
    }
  } catch (e) { wakeLock = null; }
}
document.addEventListener('visibilitychange', () => { if (!document.hidden) syncWake(); });

/* dead covers walk the mirror list before falling back to the identicon, since
   a cover 403s for the same reason its game does */
document.addEventListener('error', (e) => {
  const img = e.target;
  if (!img || img.tagName !== 'IMG' || img.dataset.ph) return;
  if (img.dataset.alt) {
    let alts = [];
    try { alts = JSON.parse(img.dataset.alt) || []; } catch (e) { alts = []; }
    if (alts.length) {
      img.dataset.alt = JSON.stringify(alts.slice(1));
      img.src = alts[0];
      return;
    }
  }
  const orig = img.dataset.mirrorOf || img.getAttribute('src') || '';
  const mirrors = cdnMirrors(orig);
  if (!img.dataset.mirrorOf && mirrors.length > 1) img.dataset.mirrorOf = orig;
  const step = Number(img.dataset.mirrorStep || 0) + 1;
  if (step < mirrors.length) {
    img.dataset.mirrorStep = String(step);
    img.src = mirrors[step];
    return;
  }
  img.dataset.ph = '1';
  if (img.parentElement && img.parentElement.classList.contains('thumb')) { img.classList.add('is-dead'); return; }
  if (img.parentElement && img.parentElement.classList.contains('sc-art-plate')) {
    img.parentElement.classList.replace('sc-art-plate', 'sc-art-ph');
    img.remove();
    return;
  }
  const host = img.closest('[title]');
  img.src = identicon((host && host.getAttribute('title')) || 'arcade');
}, true);

/* ---------------- tiny helpers ---------------- */
const $ = (sel, root = document) => root.querySelector(sel);
const $$ = (sel, root = document) => Array.from(root.querySelectorAll(sel));
const esc = (s) => String(s == null ? '' : s).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const fmt = (n) => Number(n).toLocaleString('en-US');
const icon = (name, cls = 'ico') => `<svg class="${cls}" aria-hidden="true"><use href="#i-${name}"></use></svg>`;
const decodeEntities = (s) => String(s)
  .replace(/&amp;/g, '&').replace(/&lt;/g, '<').replace(/&gt;/g, '>')
  .replace(/&quot;/g, '"').replace(/&#0?39;/g, "'").replace(/&apos;/g, "'");
const findStash = (id) => CONFIG.stashes.find((s) => s.id === id) ||
  (CONFIG.tools && CONFIG.tools.id === id ? CONFIG.tools : null);
const slug = (s) => String(s).toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '').slice(0, 48) || 'game';

function toast(msg, kind) {
  const el = document.createElement('div');
  el.className = 'toast' + (kind === 'err' ? ' err' : '');
  el.textContent = msg;
  $('#toasts').appendChild(el);
  setTimeout(() => { el.style.opacity = '0'; el.style.transition = 'opacity .2s steps(2)'; }, 3200);
  setTimeout(() => el.remove(), 3600);
}

let closeModalFn = null;
function openModal({ title, body, footer, onMount, wide }) {
  closeModal();
  const wrap = document.createElement('div');
  wrap.className = 'modal-backdrop';
  wrap.innerHTML = `
    <div class="modal" role="dialog" aria-modal="true" aria-label="${esc(title)}" style="${wide ? 'max-width:940px' : ''}">
      <div class="modal-head">
        <h3>${esc(title)}</h3>
        <button class="x" data-close aria-label="Close">X</button>
      </div>
      <div class="modal-body">${body}</div>
      ${footer ? `<div class="modal-foot">${footer}</div>` : ''}
    </div>`;
  document.body.appendChild(wrap);
  wrap.addEventListener('click', (e) => { if (e.target === wrap || e.target.closest('[data-close]')) closeModal(); });
  const onKey = (e) => { if (e.key === 'Escape') closeModal(); };
  document.addEventListener('keydown', onKey);
  closeModalFn = () => { document.removeEventListener('keydown', onKey); wrap.remove(); closeModalFn = null; };
  if (onMount) onMount(wrap);
  return closeModalFn;
}
function closeModal() { if (closeModalFn) closeModalFn(); }

function download(filename, text, type = 'application/json') {
  const blob = new Blob([text], { type });
  const a = document.createElement('a');
  a.href = URL.createObjectURL(blob);
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  setTimeout(() => { URL.revokeObjectURL(a.href); a.remove(); }, 4000);
}
/* ================= credits ================= */
const CREDITS = {
  owner: 'St4tue',
  shelves: [
    ['GN-Math', 'freebuisness'],
    ['Darknux', 'daknux'],
    ['uGS', 'bubbls'],
    ['ProjectScratch', 'scratch \u00b7 game authors'],
    ['Noah\u2019s Hub', 'NoahsAmazingTutoringHelp'],
    ['Maybe Truffled', 'lauraevan'],
    ['Chicken Kings Vault', 'carbonicality'],
    ['StrongD0g', 'strongdoggames'],
    ['4games', 'learningapi'],
    ['Seraph', 'a456pur'],
    ['3kh0', '3kh0'],
    ['Legoshi\u2019s Collection', 'orion222222'],
    ['St4tue\u2019s Collection', 'orion222222 \u00b7 ports']
  ],
  proxies: [
    ['Refract', 'two cloudfront mirrors'],
    ['Solara', 'single-document proxy'],
    ['InvsiBrowser', 'mkmshoes.com'],
    ['Aether', 'three study portals']
  ],
  media: [
    ['YouTube', 'hosted watch build'],
    ['Build', 'orion222222/typer1'],
    ['FMHY', 'the wiki, mirrored in']
  ],
  built: [
    ['Everything', 'one html file'],
    ['Framework', 'none \u2014 vanilla js'],
    ['Saves + settings', 'localStorage, this device'],
    ['Delivery', 'jsDelivr'],
    ['Type', 'Grandstander + Inter']
  ]
};

const YAPPIN_SVG = '<svg viewBox="0 0 64 64" aria-hidden="true"><rect width="64" height="64" rx="12" fill="#F4652A"/><circle cx="17.5" cy="24" r="6.6" fill="#fff"/><circle cx="46.5" cy="24" r="6.6" fill="#fff"/><path d="M32 14.5c12.6 0 19.7 8.6 19.7 17.9S43.7 48.5 32 48.5s-19.7-6.9-19.7-16.1S19.4 14.5 32 14.5z" fill="#fff"/><rect x="21.2" y="28" width="6.6" height="10.4" rx="3.3" fill="#F4652A"/><rect x="36.2" y="28" width="6.6" height="10.4" rx="3.3" fill="#F4652A"/><path d="M25.6 40.4h12.8a6.4 6.4 0 0 1-12.8 0z" fill="#F4652A"/></svg>';

function creditRows(list) {
  return list.map(([name, who]) => `
        <div class="cred-row"><span>${esc(name)}</span><em>${esc(who)}</em></div>`).join('');
}

function renderCredits() {
  $('#view').innerHTML = `
    <div class="page-head">
      <div>
        <div class="eyebrow">credits</div>
        <h1 class="page-title">Credits</h1>
        <p class="page-sub">Fluxus is one HTML file with no build step and no dependencies. It stands on other people\u2019s shelves, and this is where they get named.</p>
      </div>
      <span class="chip">v${esc(CONFIG.version)}</span>
    </div>

    <section class="cred-hero">
      <div class="cred-mark">S4</div>
      <div class="cred-who">
        <h2>${esc(CREDITS.owner)}</h2>
        <p>Owner, builder, maintainer. Every shelf, rail, save bridge and pixel in here was wired by hand.</p>
      </div>
      <div class="cred-actions">
        <button class="btn" data-act="social-discord">${icon('discord')} Discord</button>
        <button class="btn" data-act="social-yappin"><svg class="ico" viewBox="0 0 64 64" aria-hidden="true"><rect width="64" height="64" rx="12" fill="#F4652A"/><circle cx="17.5" cy="24" r="6.6" fill="#fff"/><circle cx="46.5" cy="24" r="6.6" fill="#fff"/><path d="M32 14.5c12.6 0 19.7 8.6 19.7 17.9S43.7 48.5 32 48.5s-19.7-6.9-19.7-16.1S19.4 14.5 32 14.5z" fill="#fff"/><rect x="21.2" y="28" width="6.6" height="10.4" rx="3.3" fill="#F4652A"/><rect x="36.2" y="28" width="6.6" height="10.4" rx="3.3" fill="#F4652A"/><path d="M25.6 40.4h12.8a6.4 6.4 0 0 1-12.8 0z" fill="#F4652A"/></svg> yappin.gg</button>
        <a class="btn" href="${esc(CONFIG.links.doc)}" target="_blank" rel="noopener noreferrer">${icon('book')} Our doc</a>
      </div>
    </section>

    <div class="cred-grid">
      <div class="cred-card">
        <h3>Game shelves</h3>${creditRows(CREDITS.shelves)}
      </div>
      <div class="cred-card">
        <h3>Proxies</h3>${creditRows(CREDITS.proxies)}
        <p class="cred-note" style="margin:12px 0 10px">Browsers are embedded, never modified. Your own entries stay on this device.</p>
      </div>
      <div class="cred-card">
        <h3>Search + media</h3>${creditRows(CREDITS.media)}
      </div>
      <div class="cred-card">
        <h3>Built with</h3>${creditRows(CREDITS.built)}
        <div class="cred-tags">
          <span class="cred-tag">no tracker</span>
          <span class="cred-tag">no account</span>
          <span class="cred-tag">no build</span>
        </div>
      </div>
    </div>

    <p class="cred-note cred-fine">Every game, cover, proxy and wiki page here belongs to whoever made it — Fluxus only points at it. Nothing is hosted, copied or modified by this page.</p>

    <footer class="legal"><span>thanks to everyone who reported a broken game</span><span>fluxus v${esc(CONFIG.version)}</span></footer>`;

  $('[data-act="social-discord"]', $('#view')).onclick = () => openSocialSoon('discord');
  $('[data-act="social-yappin"]', $('#view')).onclick = () => openSocialSoon('yappin');
}

// Both servers are invite-only for now, so the logos open this instead of a dead link.
function openSocialSoon(kind) {
  const discord = kind === 'discord';
  const name = discord ? 'Discord' : 'yappin.gg';
  openModal({
    title: name,
    body: `
      <div class="soon-body">
        <div class="soon-head">
          <span class="soon-ico${discord ? '' : ' brand-yappin'}">${discord ? '<svg viewBox="0 0 24 24" aria-hidden="true"><use href="#i-discord"></use></svg>' : YAPPIN_SVG}</span>
          <div>
            <div class="eyebrow">coming soon</div>
            <h3 style="margin:2px 0 0">${discord ? 'invite not live yet' : 'link not live yet'}</h3>
          </div>
        </div>
        <p>The ${discord ? 'server invite' : 'server link'} isn\u2019t live yet. Once it opens, this logo takes you straight in \u2014 nothing else to remember.</p>
        <p>Until then, the changelog and the doc are the places to keep up.</p>
      </div>`,
    footer: '<button class="btn primary" data-close>Got it</button>'
  });
}

document.addEventListener('click', (e) => {
  const btn = e.target && e.target.closest ? e.target.closest('[data-social]') : null;
  if (btn) openSocialSoon(btn.dataset.social);
});


/* ================= christmas ================= */
const xmasOn = () => SETTINGS.theme === 'xmas';

// The real artwork slots in here as data: URIs. Empty means the drawn SVG below
// stands in, so the theme never renders a hole.
const XMAS_ASSETS = {
  scene: 'xmas-scene.webp',
  mark: 'xmas-mark.webp'
};

const XMAS_MARK = `<svg viewBox="0 0 200 200" aria-hidden="true" focusable="false">
  <g fill="none" stroke="#C9A46B" stroke-width="5.5" stroke-linecap="round">
    <path d="M83 60 C76 46 62 32 42 20"/>
    <path d="M72 46 L50 45"/>
    <path d="M61 34 L41 32"/>
    <path d="M50 24 L32 20"/>
    <path d="M117 58 C124 44 138 30 158 20"/>
    <path d="M128 45 L150 44"/>
    <path d="M139 34 L159 32"/>
    <path d="M150 24 L168 20"/>
  </g>
  <g fill="#ffffff">
    <rect x="56" y="47" width="40" height="117" rx="11"/>
    <rect x="56" y="47" width="94" height="34" rx="11"/>
    <rect x="56" y="94" width="74" height="30" rx="11"/>
  </g>
  <path d="M116 45 h32 a11 11 0 0 1 11 11 v3 a7 7 0 0 1 -9 5 a8 8 0 0 1 -12 3 a9 9 0 0 1 -14 0 a7 7 0 0 1 -9 -6 a8 8 0 0 1 -3 -8 a10 10 0 0 1 4 -8 z" fill="#E8F4FF"/>
  <circle cx="128" cy="109" r="13.5" fill="#E5242B"/>
  <ellipse cx="122.5" cy="104" rx="4.2" ry="2.6" fill="#ffffff" opacity=".8" transform="rotate(-28 122.5 104)"/>
</svg>`;

// The artwork is a separate file now; if it is missing the drawn mark stands in.
window.xmasMarkFallback = (img) => { if (img.parentNode) img.parentNode.innerHTML = XMAS_MARK; };

// The scene is built once at boot and swapped in only while the theme is live.
function xmasSceneSVG() {
  const pine = (x, base, h, w, fill) => {
    let out = '';
    for (let i = 0; i < 3; i++) {
      const bh = h * (0.58 - i * 0.14);
      const bw = w * (1 - i * 0.22);
      const by = base - i * h * 0.19;
      out += `<path d="M${x.toFixed(0)} ${(by - bh).toFixed(0)} L${(x + bw / 2).toFixed(0)} ${by.toFixed(0)} L${(x - bw / 2).toFixed(0)} ${by.toFixed(0)} Z" fill="${fill}"/>`;
    }
    return out;
  };
  const drifting = (i) => (i % 3 === 0 ? 1.18 : i % 3 === 1 ? 0.92 : 0.7);

  let far = '';
  for (let i = 0; i < 26; i++) {
    const x = 20 + i * 78;
    const h = (140 + ((i * 53) % 110)) * drifting(i);
    far += pine(x, 872, h, h * 0.46, '#1b3161');
  }
  let near = '';
  [[24, 906, 300, 150], [96, 918, 236, 120], [1660, 900, 330, 165], [1750, 918, 250, 128],
    [1832, 900, 300, 150], [1908, 916, 210, 110], [1596, 916, 180, 92]].forEach(([x, b, h, w]) => {
    near += pine(x, b, h, w, '#16274c');
  });
  const blue = [[470, 966, 470, 220], [596, 1000, 380, 180], [352, 998, 300, 146], [700, 1010, 300, 148]]
    .map(([x, b, h, w]) => pine(x, b, h, w, 'url(#xmPine2)')).join('');

  return `<svg viewBox="0 0 1920 1080" preserveAspectRatio="xMidYMax slice" aria-hidden="true" focusable="false" data-flux-off>
  <defs>
    <linearGradient id="xmSky" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#000004"/><stop offset=".55" stop-color="#02040b"/><stop offset="1" stop-color="#081325"/>
    </linearGradient>
    <linearGradient id="xmMount" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#5c86d8"/><stop offset="1" stop-color="#24406e"/>
    </linearGradient>
    <linearGradient id="xmMount2" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#3d63ad"/><stop offset="1" stop-color="#1c3055"/>
    </linearGradient>
    <linearGradient id="xmSnowBack" x1="0" y1="0" x2="1" y2="0">
      <stop offset="0" stop-color="#b9d1ec"/><stop offset=".55" stop-color="#d9e8f8"/><stop offset="1" stop-color="#eef6ff"/>
    </linearGradient>
    <linearGradient id="xmSnowFront" x1="0" y1="0" x2=".8" y2="1">
      <stop offset="0" stop-color="#f4faff"/><stop offset=".5" stop-color="#ffffff"/><stop offset="1" stop-color="#e6f1ff"/>
    </linearGradient>
    <linearGradient id="xmPine2" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#8fb4e6"/><stop offset="1" stop-color="#43649c"/>
    </linearGradient>
    <linearGradient id="xmBoard" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#FFBB78"/><stop offset="1" stop-color="#EC9245"/>
    </linearGradient>
    <radialGradient id="xmGlow">
      <stop offset="0" stop-color="#ffffff" stop-opacity=".3"/>
      <stop offset=".55" stop-color="#cfe4ff" stop-opacity=".1"/>
      <stop offset="1" stop-color="#ffffff" stop-opacity="0"/>
    </radialGradient>
  </defs>

  <rect width="1920" height="1080" fill="url(#xmSky)"/>
  <ellipse cx="955" cy="470" rx="520" ry="380" fill="url(#xmGlow)"/>

  <path d="M300 760 L516 404 L716 760 Z" fill="url(#xmMount)" opacity=".85"/>
  <path d="M430 760 L614 490 L812 760 Z" fill="url(#xmMount2)" opacity=".9"/>

  <path d="M-40 806 C 240 690 520 716 780 752 C 1040 790 1250 706 1500 700 C 1706 696 1846 736 1960 776 L1960 1090 L-40 1090 Z" fill="url(#xmSnowBack)"/>

  <g>${far}</g>
  <g>${blue}</g>
  <g>${near}</g>

  <path d="M-40 900 C 300 792 620 838 900 886 C 1210 940 1430 828 1960 862 L1960 1090 L-40 1090 Z" fill="url(#xmSnowFront)"/>
  <ellipse cx="660" cy="898" rx="720" ry="34" fill="#bcd3ec" opacity=".3"/>
  <ellipse cx="1520" cy="884" rx="540" ry="28" fill="#c6dcf2" opacity=".24"/>
  <ellipse cx="300" cy="1010" rx="420" ry="26" fill="#ffffff" opacity=".55"/>

  <g class="xmas-prop">
    <path d="M236 782 V664 h140 v118 Z" fill="#3b2340"/>
    <path d="M216 668 L306 598 L398 668 Z" fill="#5a3a63"/>
    <path d="M210 670 L306 594 L404 670 L396 684 L306 612 L218 684 Z" fill="#f2f9ff"/>
    <rect x="252" y="684" width="36" height="32" rx="4" fill="#7ba9e4"/>
    <rect x="318" y="684" width="36" height="32" rx="4" fill="#7ba9e4"/>
    <rect x="292" y="740" width="32" height="42" rx="4" fill="#241627"/>
    <path d="M410 790 V722 h98 v68 Z" fill="#42284a"/>
    <path d="M394 726 L459 682 L525 726 Z" fill="#6a4570"/>
    <path d="M388 728 L459 678 L531 728 L523 740 L459 694 L396 740 Z" fill="#f2f9ff"/>
    <rect x="438" y="742" width="42" height="26" rx="4" fill="#7ba9e4" opacity=".8"/>
  </g>

  <g class="xmas-prop">
    <ellipse cx="1652" cy="908" rx="180" ry="32" fill="#fdf3f8" opacity=".7"/>
    <rect x="1640" y="356" width="26" height="548" rx="10" fill="#f4f8ff"/>
    <g fill="#E04A55">
      <rect x="1640" y="392" width="26" height="32" rx="8"/>
      <rect x="1640" y="460" width="26" height="32" rx="8"/>
      <rect x="1640" y="528" width="26" height="32" rx="8"/>
      <rect x="1640" y="596" width="26" height="32" rx="8"/>
      <rect x="1640" y="664" width="26" height="32" rx="8"/>
      <rect x="1640" y="732" width="26" height="32" rx="8"/>
      <rect x="1640" y="800" width="26" height="32" rx="8"/>
      <rect x="1640" y="868" width="26" height="28" rx="8"/>
    </g>
    <g transform="rotate(-3 1630 436)">
      <path d="M1386 446 L1462 396 L1656 406 L1656 478 L1462 488 Z" fill="url(#xmBoard)"/>
      <text x="1544" y="460" text-anchor="middle" font-family="Inter,system-ui,sans-serif" font-size="52" font-weight="700" fill="#3a2415" letter-spacing="1">Fluxus</text>
    </g>
    <circle cx="1653" cy="342" r="27" fill="#ffffff"/>
    <path d="M1628 346 a25 25 0 0 0 50 0 z" fill="#F3D07A"/>
    <circle cx="1653" cy="342" r="27" fill="none" stroke="#e6eef8" stroke-width="2"/>
  </g>

  <ellipse cx="520" cy="958" rx="300" ry="30" fill="#ffffff" opacity=".28"/>
  <ellipse cx="1240" cy="948" rx="360" ry="26" fill="#ffffff" opacity=".2"/>
</svg>`;
}

function renderXmasScene() {
  const host = $('#xmasScene');
  if (!host || host.dataset.built) return;
  host.dataset.built = '1';
  // The drawn scene shows at once; the artwork swaps in when it has loaded, so a
  // slow or missing file never leaves a hole.
  host.innerHTML = xmasSceneSVG();
  if (!XMAS_ASSETS.scene) return;
  const art = new Image();
  art.onload = () => {
    host.innerHTML = '';
    host.style.backgroundImage = 'url("' + XMAS_ASSETS.scene + '")';
    host.classList.add('has-art');
  };
  art.src = XMAS_ASSETS.scene;
}

/* ---------------- snowfall (home only, over the scene, under modals) ---------------- */
const SNOW = { raf: 0, flakes: [], dpr: 1, canvas: null, ctx: null, last: 0, still: false };

function snowSeed() {
  const area = (window.innerWidth * window.innerHeight) / 1000;
  const count = Math.max(48, Math.min(150, Math.round(area / 12)));
  SNOW.flakes = Array.from({ length: count }, () => ({
    x: Math.random() * window.innerWidth,
    y: Math.random() * window.innerHeight,
    r: 0.9 + Math.random() * 1.9,
    v: 10 + Math.random() * 32,
    sway: 6 + Math.random() * 22,
    phase: Math.random() * Math.PI * 2,
    rate: 0.5 + Math.random() * 1.2,
    a: 0.3 + Math.random() * 0.6
  }));
}

function snowPaint(now) {
  const c = SNOW.canvas, ctx = SNOW.ctx;
  if (!c || !ctx) return;
  const w = window.innerWidth, h = window.innerHeight;
  const dt = Math.min(0.05, (now - (SNOW.last || now)) / 1000);
  SNOW.last = now;
  ctx.setTransform(SNOW.dpr, 0, 0, SNOW.dpr, 0, 0);
  ctx.clearRect(0, 0, w, h);
  ctx.fillStyle = '#ffffff';
  const t = now / 1000;
  for (const f of SNOW.flakes) {
    if (!SNOW.still) {
      f.y += f.v * dt;
      f.x += Math.sin(t * f.rate + f.phase) * f.sway * dt;
    }
    if (f.y > h + 8) { f.y = -8; f.x = Math.random() * w; }
    if (f.x < -8) f.x = w + 8;
    else if (f.x > w + 8) f.x = -8;
    ctx.globalAlpha = f.a;
    ctx.beginPath();
    ctx.arc(f.x, f.y, f.r, 0, 6.2832);
    ctx.fill();
  }
  ctx.globalAlpha = 1;
}

function startSnow() {
  const c = $('#snowfall');
  if (!c || SNOW.raf) return;
  SNOW.canvas = c;
  SNOW.ctx = c.getContext('2d');
  if (!SNOW.ctx) return;
  SNOW.dpr = Math.min(window.devicePixelRatio || 1, 2);
  c.width = Math.floor(window.innerWidth * SNOW.dpr);
  c.height = Math.floor(window.innerHeight * SNOW.dpr);
  // The motion toggle covers UI wobble; falling snow is the point of the season,
  // so only the OS-level reduced-motion preference freezes it.
  SNOW.still = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  SNOW.last = 0;
  if (!SNOW.flakes.length || SNOW.resized !== window.innerWidth) {
    snowSeed();
    SNOW.resized = window.innerWidth;
  }
  document.body.classList.add('snowing');
  const loop = (now) => {
    if (!SNOW.canvas || !SNOW.canvas.isConnected) { SNOW.raf = 0; return; }
    snowPaint(now);
    if (SNOW.still) { SNOW.raf = 0; return; }
    SNOW.raf = requestAnimationFrame(loop);
  };
  snowPaint(performance.now());
  if (!SNOW.still) SNOW.raf = requestAnimationFrame(loop);
}

function stopSnow() {
  if (SNOW.raf) cancelAnimationFrame(SNOW.raf);
  SNOW.raf = 0;
  SNOW.flakes = [];
  SNOW.canvas = null;
  SNOW.ctx = null;
  document.body.classList.remove('snowing');
  const c = $('#snowfall');
  if (c && c.getContext) {
    const ctx = c.getContext('2d');
    if (ctx) ctx.clearRect(0, 0, c.width, c.height);
  }
}

function syncSnow() {
  const { seg } = parseRoute();
  const root = seg[0] || 'home';
  const want = root === 'home' && xmasOn() && !document.body.classList.contains('immersive');
  if (want && !SNOW.raf && !document.body.classList.contains('snowing')) startSnow();
  else if (!want && document.body.classList.contains('snowing')) stopSnow();
}

window.addEventListener('resize', () => {
  if (document.body.classList.contains('snowing')) { stopSnow(); startSnow(); }
});

/* ================= navigation ================= */
const NAV = [
  { id: 'home', label: 'Home', icon: 'home', hash: '#/home' },
  { id: 'games', label: 'Games', icon: 'pad', hash: '#/games' },
  { id: 'browser', label: 'Browser', icon: 'globe', hash: '#/browser' },
  { id: 'youtube', label: 'YouTube', icon: 'play', hash: '#/youtube' },
  { id: 'music', label: 'Music', icon: 'music', hash: '#/music' },
  { id: 'tools', label: 'Tools', icon: 'wrench', hash: '#/tools' },
  { id: 'fmhy', label: 'FMHY', icon: 'book', hash: '#/fmhy' }
];

const STASH_COUNTS = { gnmath: '850+', darknux: '630', ugs: '2,800+', scratch: '1', noah: '440+',
  seraph: '501', truffled: '6,000+', chickenkings: '820', strongdog: '250+', fourgames: '260',
  legoshi: '5', '3kh0': '143', st4tue: '3' };
const stashCount = (st) => {
  if (st.id === 'scratch') return String((st.ids || []).length);
  return STASH_COUNTS[st.id] || '?';
};
const gamesWord = (n) => (String(n) === '1' ? 'game' : 'games');

function renderDock() {
  const socials = $('#brandLinks');
  $('#dock').innerHTML = `
    <button class="dock-brand" data-nav="#/" title="Fluxus — home">
      <span class="mark" aria-hidden="true">F</span>
      <span class="txt"><b>Fluxus</b><small>st4tues arcade</small></span>
    </button>
    <div class="dock-group">
      ${NAV.map((n) => `
        <button class="dock-btn" data-nav="${n.hash || ''}" ${n.soon ? 'disabled aria-disabled="true"' : ''} title="${esc(n.label)}${n.soon ? ' — coming soon' : ''}">
          ${icon(n.icon)}<span>${esc(n.label)}</span>
          ${n.soon ? '<span class="soon">soon</span>' : ''}
        </button>`).join('')}
    </div>
    <div class="dock-right">
      <span class="dock-sep" aria-hidden="true"></span>
      <button class="dock-btn" data-nav="#/settings" title="Settings">${icon('gear')}<span>Settings</span></button>
    </div>`;
  if (socials) {
    if (SETTINGS.navpos === 'bottom') document.body.appendChild(socials);
    else $('#dock').insertBefore(socials, $('#dock').querySelector('.dock-group'));
  }
  $('#dock').onclick = (e) => {
    const btn = e.target.closest('[data-nav]');
    if (btn && !btn.disabled) goHash(btn.dataset.nav);
  };
  // the markup is fresh, so the active marker has to be painted again
  const route = parseRoute();
  setDockActive(route.seg[0] || 'home', route.seg);
}

function setDockActive(root, seg) {
  const map = { stash: 'games', play: 'games', p: 'games', browse: 'browser', jikan: 'tools' };
  let active = map[root] || root;
  if (seg && seg[1] === CONFIG.tools.id && (root === 'play' || root === 'stash')) active = 'tools';
  $$('#dock .dock-btn').forEach((b) => {
    const target = (b.dataset.nav || '').replace('#/', '');
    if (target === active) b.setAttribute('aria-current', 'page');
    else b.removeAttribute('aria-current');
  });
}

/* ================= cdn loaders ================= */
/* jsDelivr refuses every file in a repo snapshot over 50 MB ("Package size
   exceeded the configured limit of 50 MB"), and whether a given edge has an
   oversized snapshot for a ref is a coin flip. So a jsDelivr URL is never one
   URL: it is a short list of the same file on refs and hosts that may answer. */
function cdnMirrors(url) {
  const list = [url];
  const m = /^https:\/\/cdn\.jsdelivr\.net\/gh\/([^/]+)\/([^/@]+)@([^/]+)(\/.*)?$/.exec(url);
  if (!m) return list;
  const user = m[1], repo = m[2], ref = m[3], tail = m[4] || '';
  for (const alt of ['latest', 'main', 'master']) {
    if (alt !== ref) list.push('https://cdn.jsdelivr.net/gh/' + user + '/' + repo + '@' + alt + tail);
  }
  list.push('https://raw.githack.com/' + user + '/' + repo + '/' + ref + tail);
  list.push('https://raw.githubusercontent.com/' + user + '/' + repo + '/' + ref + tail);
  return list;
}

function mirrorHost(url) {
  const m = /^https:\/\/cdn\.jsdelivr\.net\/gh\/([^/]+)\/([^/@]+)@([^/]+)(\/.*)?$/.exec(url);
  if (!m) return url;
  return 'https://raw.githack.com/' + m[1] + '/' + m[2] + '/' + m[3] + (m[4] || '/');
}

async function fetchOne(url, ms) {
  const ctl = new AbortController();
  const timer = setTimeout(() => ctl.abort(), ms);
  try {
    const res = await fetch(url, { signal: ctl.signal, mode: 'cors', cache: 'force-cache' });
    if (!res.ok) throw new Error('HTTP ' + res.status);
    return await res.text();
  } finally { clearTimeout(timer); }
}

// Returns the text plus the URL that answered, so a document's relative assets
// can be based on the host that actually served it.
async function fetchTextAt(url, ms) {
  const deadline = Date.now() + (ms || 20000);
  let lastErr;
  for (const candidate of cdnMirrors(url)) {
    const left = deadline - Date.now();
    if (left < 1500) break;
    try {
      return { text: await fetchOne(candidate, Math.min(left, Math.max(8000, Math.round(left / 2)))), url: candidate };
    } catch (err) { lastErr = err; }
  }
  throw lastErr || new Error('no mirror answered');
}

async function fetchText(url, ms) {
  return (await fetchTextAt(url, ms)).text;
}
async function firstOk(urls, parse) {
  let lastErr;
  for (const u of urls) {
    try { return parse(await fetchText(u)); }
    catch (e) { lastErr = e; }
  }
  throw lastErr || new Error('unreachable');
}
function jsField(body, key) {
  const m = body.match(new RegExp(key + '\\s*:\\s*"((?:[^"\\\\]|\\\\.)*)"'));
  if (!m) return '';
  try { return JSON.parse('"' + m[1] + '"'); } catch (e) { return m[1]; }
}
function prettyName(raw) {
  return raw.replace(/^cl/, '')
    .replace(/([a-z])([A-Z])/g, '$1 $2')
    .replace(/([0-9])([A-Za-z])/g, '$1 $2')
    .replace(/([A-Za-z])([0-9])/g, '$1 $2')
    .replace(/[_-]+/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
    .replace(/\b[a-z]/g, (c) => c.toUpperCase());
}

// Two Unity ports ship a single file over jsDelivr's 20 MB cap and only boot
// when their assets are same-origin, so they stay off the shelf instead of
// showing up as dead cards.
const THREEKH0_SKIP = { superhot: 1, 'papery-planes': 1 };

const LOADERS = {
  async zones(st) {
    const raw = await firstOk(st.zones, (t) => JSON.parse(t));
    return raw
      .filter((g) => g && g.name && g.url && !/^\[!\]/.test(g.name))
      .map((g) => ({
        id: String(g.id),
        name: g.name,
        url: String(g.url).replace('{HTML_URL}', st.html).replace('{COVER_URL}', st.covers),
        cover: String(g.cover || '').replace('{COVER_URL}', st.covers).replace('{HTML_URL}', st.html),
        author: g.author || ''
      }));
  },
  async noah(st) {
    const text = await fetchText(st.manifest);
    const objs = text.match(/\{[\s\S]*?\}(?=,|\s*\])/g) || [];
    return objs.map((body) => {
      const name = jsField(body, 'title');
      return {
        id: slug(name) || String(Math.random()).slice(2),
        name: name,
        url: jsField(body, 'url'),
        cover: jsField(body, 'image'),
        author: ''
      };
    }).filter((g) => g.name && g.url);
  },
  async ugs(st) {
    const text = await fetchText(st.manifest, 30000);
    const m = text.match(/files\s*=\s*\[([\s\S]*?)\]/);
    if (!m) throw new Error('manifest parse failed');
    const files = JSON.parse('[' + m[1] + ']');
    return files.map((f) => ({ id: f, name: prettyName(f), url: st.base + '/' + f + '.html', cover: '' }));
  },
  async scratch(st) {
    return (st.ids || []).map((g) => ({
      id: String(g.id),
      name: g.name || 'Scratch project ' + g.id,
      url: 'https://scratch.mit.edu/projects/' + g.id + '/embed',
      cover: 'https://uploads.scratch.mit.edu/get_image/project/' + g.id + '_480x360.png',
      raw: true
    }));
  },
  async list(st) { return (st.games || []).slice(); },
  // Seraph ships no json manifest: its catalog page is the manifest.
  async seraph(st) {
    const html = await fetchText(st.catalog, 30000);
    const re = /<a[^>]*href="([^"]+)"[^>]*>\s*<div class="button"[^>]*style="background-image:\s*url\('([^']*)'\);"[^>]*>\s*<h2>([\s\S]*?)<\/h2>([\s\S]*?)<\/div>\s*<\/a>/g;
    const out = [];
    let m;
    while ((m = re.exec(html))) {
      const name = decodeEntities(m[3].replace(/<[^>]*>/g, '')).trim();
      if (!name || !m[1]) continue;
      const blurb = (m[4].match(/<p>([\s\S]*?)<\/p>/) || [])[1];
      out.push({
        id: slug(m[1].replace(/\/index\.html$/, '')),
        name,
        url: /^https?:/i.test(m[1]) ? m[1] : st.base + m[1].replace(/^\.?\//, ''),
        cover: m[2] ? st.covers + m[2].split('/').pop() : '',
        desc: blurb ? decodeEntities(blurb.replace(/<[^>]*>/g, '')).trim() : ''
      });
    }
    if (!out.length) throw new Error('catalog parse failed');
    return out;
  },
  // GAME_DATA rows: [source, launch path, icon path, display name, direct?]
  async truffled(st) {
    const text = await fetchText(st.catalog, 30000);
    const re = /\[\s*"([^"]*)"\s*,\s*"([^"]*)"\s*,\s*"([^"]*)"\s*,\s*"([^"]*)"\s*(?:,\s*(?:true|false)\s*)?\]/g;
    const out = [];
    let m;
    while ((m = re.exec(text))) {
      const name = m[4].trim();
      if (!name || !m[2] || /^\[\[/.test(name)) continue;
      out.push({
        id: String(out.length),
        name,
        url: /^https?:/i.test(m[2]) ? m[2] : st.base + m[2],
        cover: !m[3] ? '' : /^https?:/i.test(m[3]) ? m[3] : st.base + m[3]
      });
    }
    if (!out.length) throw new Error('catalog parse failed');
    return out;
  },
  // games.json: [{ name, html, img }]
  async ckv(st) {
    const raw = JSON.parse(await fetchText(st.manifest, 30000));
    if (!Array.isArray(raw)) throw new Error('manifest parse failed');
    return raw.filter((g) => g && g.name && g.html).map((g, i) => ({
      id: String(i),
      name: String(g.name),
      url: st.base + encodeURIComponent(g.html),
      cover: g.img ? st.covers + encodeURIComponent(g.img) : ''
    }));
  },
  // math.json: [{ title, url, image }]. Paths are either relative to the repo
  // root or absolute links to the repo's own CDN, which refuses to be framed.
  async fourgames(st) {
    const raw = JSON.parse(await fetchText(st.manifest, 30000));
    if (!Array.isArray(raw)) throw new Error('manifest parse failed');
    const abs = (u) => /^https?:\/\//i.test(u);
    const join = (base, u) => base + u.replace(/^\.?\//, '');
    return raw.filter((g) => g && (g.title || g.name) && g.url).map((g, i) => {
      const name = String(g.title || g.name).trim();
      const raw = String(g.url).trim();
      let href, alt;
      if (abs(raw)) {
        href = raw.replace(/^https?:\/\/cdn\.gitdelivr\.in\/gh\/([^/]+)\/([^/]+)\/([^/]+)\//i, 'https://cdn.jsdelivr.net/gh/$1/$2@$3/');
        // jsdelivr refuses files over 20 MB; the repo's own CDN still serves them.
        alt = /^https?:\/\/cdn\.gitdelivr\.in\//i.test(raw) ? raw : '';
      } else {
        href = join(st.base, raw);
        alt = st.mirror ? join(st.mirror, raw) : '';
      }
      const img = String(g.image || '').trim();
      return {
        id: slug(name) || 'g' + i,
        name,
        url: href,
        alt: alt && alt !== href ? alt : '',
        cover: img ? (abs(img) ? img : join(st.base, img)) : ''
      };
    });
  },
  // index.html cards: <a href class="card"><img><figcaption>
  async strongdog(st) {
    const html = await fetchText(st.catalog, 30000);
    const re = /<a href="([^"]+)" class="card">\s*<img src="([^"]*)"[^>]*>\s*<\/img>\s*<figcaption[^>]*>([\s\S]*?)<\/figcaption>/g;
    const out = [];
    let m;
    while ((m = re.exec(html))) {
      const name = decodeEntities(m[3].replace(/<[^>]*>/g, '')).trim();
      if (!name || !m[1]) continue;
      out.push({
        id: String(out.length),
        name,
        url: st.base + encodeURI(m[1].replace(/^\.?\//, '')),
        cover: m[2] ? st.base + encodeURI(m[2].replace(/^\.?\//, '')) : ''
      });
    }
    if (!out.length) throw new Error('catalog parse failed');
    return out;
  },
  // config/games.json: [{ link, imgSrc, title }], all paths relative to the repo root
  async threekh0(st) {
    const raw = JSON.parse(await fetchText(st.manifest, 30000));
    if (!Array.isArray(raw)) throw new Error('manifest parse failed');
    const join = (u) => st.base + String(u).replace(/^\.?\//, '');
    const out = raw.filter((g) => g && g.title && g.link).map((g, i) => {
      const link = String(g.link);
      // the site's own root-absolute paths (/js/..., /assets/...) 404 once a game
      // is framed from a CDN subpath, so point them back at the repo root
      const up = '../'.repeat(link.split('/').length - 1);
      return {
        id: slug(g.title) || 'g' + i,
        name: String(g.title).trim(),
        url: join(link),
        cover: g.imgSrc ? join(g.imgSrc) : '',
        fix: [[/((?:src|href)=["'])\/(?!\/)/gi, '$1' + up + '/']]
      };
    });
    return out.filter((g) => !THREEKH0_SKIP[g.id]);
  }
};

const STASH_MEM = new Map();
// bump when a stash's shape changes, or a cached list shadows the new config
const CACHE_TAG = 'cache.v4.';

async function getStashGames(stash) {
  if (STASH_MEM.has(stash.id)) return STASH_MEM.get(stash.id);
  if (SETTINGS.cache) {
    const hit = store.get(CACHE_TAG + stash.id, null);
    if (hit && hit.d && Date.now() - hit.t < 6 * 60 * 60 * 1000) {
      STASH_MEM.set(stash.id, hit.d);
      return hit.d;
    }
  }
  const games = await LOADERS[stash.loader](stash);
  STASH_MEM.set(stash.id, games);
  if (SETTINGS.cache && games.length <= 4000) store.set(CACHE_TAG + stash.id, { t: Date.now(), d: games });
  return games;
}

/* ================= background art wall ================= */
const BGART_KEY = 'bgArt.v1';
const BGART_TILES = 30;
let bgArtSeq = 0;

function bgArtPicks() {
  const hit = store.get(BGART_KEY, null);
  if (hit && Array.isArray(hit.u) && hit.u.length >= 8 && Date.now() - hit.t < 24 * 3600 * 1000) return Promise.resolve(hit.u);
  const sources = CONFIG.stashes.filter((st) => st.covers && st.loader).slice(0, 2);
  return Promise.all(sources.map((st) => getStashGames(st).catch(() => []))).then((lists) => {
    const pool = [];
    lists.forEach((games) => games.forEach((g) => { if (g.cover && /^https?:/.test(g.cover)) pool.push(g.cover); }));
    const step = Math.max(1, Math.floor(pool.length / BGART_TILES));
    const picks = [];
    for (let i = 0; i < pool.length && picks.length < BGART_TILES; i += step) picks.push(pool[i]);
    if (picks.length) store.set(BGART_KEY, { t: Date.now(), u: picks });
    return picks;
  });
}

// Decorative only: the layer and every tile are pointer-events:none, aria-hidden
// and unlinked, so nothing here can be clicked, focused or dragged.
function renderBgArt() {
  const layer = $('#bgArt');
  if (!layer) return;
  if (SETTINGS.bg !== 'art') {
    bgArtSeq++;
    if (layer.dataset.built) { layer.innerHTML = ''; delete layer.dataset.built; }
    return;
  }
  if (layer.dataset.built) return;
  layer.dataset.built = '1';
  const seq = ++bgArtSeq;
  bgArtPicks().then((urls) => {
    if (seq !== bgArtSeq || SETTINGS.bg !== 'art' || !urls.length) return;
    // depth and tilt are seeded per index so the wall looks hand-pinned, not generated
    const tiles = urls.map((u, i) => {
      const z = (((i * 37) % 11) - 5) * 13 + (i % 3) * 9;
      const rot = (((i * 53) % 9) - 4) * 0.45;
      return `<div class="tile" style="--z:${z}px;--rot:${rot.toFixed(2)}deg"><img src="${esc(u)}" alt="" loading="lazy" decoding="async" fetchpriority="low" draggable="false" referrerpolicy="no-referrer"></div>`;
    }).join('');
    layer.innerHTML = `<div class="scene"><div class="wall">${tiles}</div></div>`;
    layer.querySelectorAll('img').forEach((img) => { img.onerror = () => img.parentNode.remove(); });
  }).catch(() => {});
}

// Cards lean toward the cursor: a shallow tilt plus a sheen that follows it.
function initCardTilt() {
  if (matchMedia('(prefers-reduced-motion: reduce)').matches) return;
  let card = null;
  const reset = (el) => {
    if (!el) return;
    el.classList.remove('tilting');
    ['--tx', '--ty', '--mx', '--my'].forEach((k) => el.style.removeProperty(k));
  };
  document.addEventListener('pointermove', (e) => {
    const hit = e.target instanceof Element ? e.target.closest('.stash-card') : null;
    if (hit !== card) {
      reset(card);
      card = hit;
      if (card) card.classList.add('tilting');
    }
    if (!card) return;
    const r = card.getBoundingClientRect();
    const px = (e.clientX - r.left) / r.width - 0.5;
    const py = (e.clientY - r.top) / r.height - 0.5;
    card.style.setProperty('--ty', (px * 9).toFixed(2) + 'deg');
    card.style.setProperty('--tx', (-py * 6).toFixed(2) + 'deg');
    card.style.setProperty('--mx', ((px + 0.5) * 100).toFixed(1) + '%');
    card.style.setProperty('--my', ((py + 0.5) * 100).toFixed(1) + '%');
  }, { passive: true });
  document.addEventListener('pointerleave', () => { reset(card); card = null; });
}

// Pointer lean for the wall: eased toward the cursor so the plane feels heavy.
function initBgParallax() {
  const layer = $('#bgArt');
  if (!layer) return;
  const still = () => matchMedia('(prefers-reduced-motion: reduce)').matches;
  let tx = 0, ty = 0, cx = 0, cy = 0, raf = 0;
  const tick = () => {
    cx += (tx - cx) * 0.055;
    cy += (ty - cy) * 0.055;
    layer.style.setProperty('--px', cx.toFixed(4));
    layer.style.setProperty('--py', cy.toFixed(4));
    if (Math.abs(tx - cx) > 0.002 || Math.abs(ty - cy) > 0.002) raf = requestAnimationFrame(tick);
    else raf = 0;
  };
  addEventListener('pointermove', (e) => {
    if (still() || SETTINGS.bg3d === 'off' || SETTINGS.bg !== 'art' || document.body.classList.contains('immersive')) return;
    tx = (e.clientX / innerWidth - 0.5) * 2;
    ty = (e.clientY / innerHeight - 0.5) * 2;
    if (!raf) raf = requestAnimationFrame(tick);
  }, { passive: true });
}

/* ================= home ================= */
function changelogHTML() {
  return CONFIG.changelog.map((rel) => `
    <div class="changelog-item">
      <h4>${esc(rel.version)}</h4>
      <div class="date">${esc(rel.date)}</div>
      <ul>${rel.items.map((pair) => `<li><b>[${esc(pair[0])}]</b>${esc(pair[1])}</li>`).join('')}</ul>
    </div>`).join('');
}
function openChangelog() {
  openModal({
    title: 'Changelogs',
    body: changelogHTML(),
    footer: '<button class="btn primary" data-close>Close</button>'
  });
}

function renderHome() {
  $('#view').innerHTML = `
    <section class="home">
      <div class="home-inner">
        <div class="title-wrap">
          <div class="xmas-mark">${XMAS_ASSETS.mark ? `<img src="${esc(XMAS_ASSETS.mark)}" alt="" onerror="xmasMarkFallback(this)">` : XMAS_MARK}</div>
          <h1 class="title">Fluxus</h1>
          <div class="marquee-rule" aria-hidden="true"></div>
        </div>
        <div class="home-actions">
          <button class="btn primary" data-act="changelog">${icon('doc')} Changelogs</button>
          <a class="btn" href="${esc(CONFIG.links.doc)}" target="_blank" rel="noopener noreferrer">${icon('book')} Our Doc</a>
          <button class="btn" data-act="random">${icon('shuffle')} Random game</button>
          <button class="btn" data-act="credits">${icon('heart')} Credits</button>
        </div>
        <p class="home-foot">Use the taskbar on the left. Thirteen shelves, four proxies and a wiki — <button class="linkish" data-act="credits">built by ${esc(CREDITS.owner)}</button></p>
      </div>
    </section>`;
  $('[data-act="changelog"]', $('#view')).onclick = openChangelog;
  $$('[data-act="credits"]', $('#view')).forEach((b) => { b.onclick = () => goHash('#/credits'); });
  const roll = $('[data-act="random"]', $('#view'));
  roll.onclick = () => randomGame(roll);
}

// One stash manifest is enough: shuffle the stashes, open the first that answers.
async function randomGame(btn) {
  const pool = CONFIG.stashes.filter((st) => st.id !== CONFIG.tools.id);
  if (!pool.length || btn.disabled) return;
  const label = btn.innerHTML;
  btn.disabled = true;
  btn.innerHTML = icon('shuffle') + ' Rolling…';
  for (const stash of pool.sort(() => Math.random() - 0.5)) {
    try {
      const games = (await getStashGames(stash) || []).filter((g) => !g.download);
      if (!games.length) continue;
      const pick = games[Math.floor(Math.random() * games.length)];
      goHash(gameHref(stash.id, pick.id));
      return;
    } catch (err) { /* try the next stash */ }
  }
  btn.disabled = false;
  btn.innerHTML = label;
  toast('No stash answered — try again', 'err');
}

const countNum = (v) => {
  const n = parseFloat(String(v).replace(/[^0-9.]/g, ''));
  return Number.isFinite(n) ? n : 0;
};
function libraryTotal() {
  const total = CONFIG.stashes.reduce((sum, st) => sum + countNum(stashCount(st)), 0);
  const rounded = total >= 1000 ? Math.round(total / 100) * 100 : total;
  return '~' + rounded.toLocaleString('en-US');
}

/* ================= tools ================= */
/* ================= music (audius) ================= */
const AUDIUS = {
  app: 'Fluxus',
  hosts: [
    'https://api.audius.co',
    'https://discoveryprovider.audius.co',
    'https://discoveryprovider2.audius.co',
    'https://discoveryprovider3.audius.co'
  ],
  host: ''
};

const MUSIC = {
  queue: [], index: -1, currentId: '', playing: false,
  shuffle: false, repeat: 0, fails: 0,
  vol: 1, muted: false, recent: [],
  genre: '', time: 'week',
  query: '', results: null, busy: false, error: '',
  playlists: {}
};

/* Audius rotates discovery nodes; remember whichever one answered last. */
function audiusHost() {
  if (AUDIUS.host) return AUDIUS.host;
  const saved = store.get('aud.host', '');
  return (AUDIUS.host = AUDIUS.hosts.indexOf(saved) >= 0 ? saved : AUDIUS.hosts[0]);
}

async function audiusGet(path, params) {
  const qs = new URLSearchParams(Object.assign({ app_name: AUDIUS.app }, params || {})).toString();
  const first = audiusHost();
  const order = [first].concat(AUDIUS.hosts.filter((h) => h !== first));
  let last = null;
  for (const host of order) {
    try {
      const res = await fetch(host + path + '?' + qs, { headers: { Accept: 'application/json' } });
      if (!res.ok) throw new Error('http ' + res.status);
      const body = await res.json();
      if (AUDIUS.host !== host) { AUDIUS.host = host; store.set('aud.host', host); }
      return body.data;
    } catch (err) { last = err; }
  }
  throw last || new Error('audius unreachable');
}

const audiusStream = (id) => audiusHost() + '/v1/tracks/' + encodeURIComponent(id) + '/stream?app_name=' + encodeURIComponent(AUDIUS.app);

function audiusTrack(raw) {
  if (!raw || !raw.id) return null;
  const art = raw.artwork || {};
  const user = raw.user || {};
  const pic = user.profile_picture || {};
  return {
    id: raw.id,
    title: raw.title || 'untitled',
    channel: user.name || user.handle || 'audius',
    thumb: art['480x480'] || art['150x150'] || pic['480x480'] || pic['150x150'] || '',
    dur: Number(raw.duration) || 0,
    link: raw.permalink ? 'https://audius.co' + raw.permalink : ''
  };
}

const audiusOk = (t) => !!t && t.is_streamable !== false && !t.is_delete && !t.is_stream_gated;

const audiusList = (data) => (Array.isArray(data) ? data : []).filter(audiusOk).map(audiusTrack).filter(Boolean);

const audiusSearch = async (q) => audiusList(await audiusGet('/v1/tracks/search', { query: q, limit: '40' }));
const audiusTrending = async () => {
  const params = { limit: '40', time: MUSIC.time || 'week' };
  if (MUSIC.genre) params.genre = MUSIC.genre;
  return audiusList(await audiusGet('/v1/tracks/trending', params));
};

const musClock = (s) => {
  s = Math.max(0, Math.round(Number(s) || 0));
  return Math.floor(s / 60) + ':' + String(s % 60).padStart(2, '0');
};

function musBoot() {
  const q = store.get('aud.queue', []);
  MUSIC.queue = Array.isArray(q) ? q.filter((x) => x && x.id) : [];
  const p = store.get('aud.playlists', {});
  MUSIC.playlists = p && typeof p === 'object' && !Array.isArray(p) ? p : {};
  MUSIC.shuffle = !!store.get('aud.shuffle', false);
  MUSIC.repeat = Number(store.get('aud.repeat', 0)) || 0;
  MUSIC.vol = Math.max(0, Math.min(1, Number(store.get('aud.vol', 1)) || 0));
  MUSIC.muted = !!store.get('aud.muted', false);
  MUSIC.genre = String(store.get('aud.genre', '') || '');
  MUSIC.time = String(store.get('aud.time', 'week') || 'week');
  const rec = store.get('aud.recent', []);
  MUSIC.recent = Array.isArray(rec) ? rec.filter((x) => x && x.id) : [];
  const last = Number(store.get('aud.index', -1));
  MUSIC.index = last >= 0 && last < MUSIC.queue.length ? last : (MUSIC.queue.length ? 0 : -1);
  musAudio();
  musMiniMount();
}

function musSave() {
  store.set('aud.queue', MUSIC.queue.map((t) => ({ id: t.id, title: t.title || '', channel: t.channel || '', thumb: t.thumb || '', dur: t.dur || 0, link: t.link || '' })));
  store.set('aud.playlists', MUSIC.playlists);
  store.set('aud.shuffle', MUSIC.shuffle);
  store.set('aud.repeat', MUSIC.repeat);
  store.set('aud.index', MUSIC.index);
  store.set('aud.vol', MUSIC.vol);
  store.set('aud.muted', MUSIC.muted);
  store.set('aud.recent', MUSIC.recent.slice(0, 30));
  store.set('aud.genre', MUSIC.genre);
  store.set('aud.time', MUSIC.time);
}

/* --- engine: one <audio>, kept outside #view so sound survives routing --- */
function musAudio() {
  let a = document.getElementById('musAudio');
  if (a) return a;
  a = document.createElement('audio');
  a.id = 'musAudio';
  a.preload = 'metadata';
  a.volume = MUSIC.vol;
  a.muted = MUSIC.muted;
  document.body.appendChild(a);
  a.addEventListener('loadedmetadata', musPaintSeek);
  a.addEventListener('durationchange', musPaintSeek);
  a.addEventListener('timeupdate', musPaintSeek);
  a.addEventListener('play', () => { MUSIC.fails = 0; MUSIC.playing = true; musPaintAll(); });
  a.addEventListener('pause', () => { if (!a.ended) { MUSIC.playing = false; musPaintAll(); } });
  a.addEventListener('ended', () => musNext(true));
  a.addEventListener('error', musFail);
  musSessionKeys();
  return a;
}

const musOnPage = () => currentHash().replace(/^#/, '').split('?')[0] === '/music';

function musFail() {
  if (!MUSIC.currentId) return;
  MUSIC.fails += 1;
  if (MUSIC.fails >= Math.max(1, MUSIC.queue.length)) {
    MUSIC.fails = 0;
    MUSIC.playing = false;
    musPaintAll();
    return toast('Audius would not stream this queue', 'err');
  }
  toast('Skipped a track that would not stream', 'err');
  musNext(true);
}

function musSessionKeys() {
  if (musSessionKeys.done || !('mediaSession' in navigator)) return;
  musSessionKeys.done = true;
  const act = navigator.mediaSession;
  const bind = (name, fn) => { try { act.setActionHandler(name, fn); } catch (e) {} };
  bind('play', () => musToggle());
  bind('pause', () => musToggle());
  bind('previoustrack', () => musPrev());
  bind('nexttrack', () => musNext(false));
}

function musSession(t) {
  if (!('mediaSession' in navigator) || typeof MediaMetadata === 'undefined') return;
  try {
    navigator.mediaSession.metadata = new MediaMetadata({
      title: t.title,
      artist: t.channel,
      album: 'Audius',
      artwork: t.thumb ? [{ src: t.thumb, sizes: '480x480', type: 'image/jpeg' }] : []
    });
  } catch (e) {}
}

function musStart(t) {
  const a = musAudio();
  MUSIC.currentId = t.id;
  MUSIC.playing = true;
  a.src = audiusStream(t.id);
  a.load();
  const p = a.play();
  if (p && p.catch) p.catch(() => { MUSIC.playing = false; musPaintAll(); });
  musSession(t);
  musRecentPut(t);
}

function musPlay(i) {
  const n = MUSIC.queue.length;
  if (!n) return;
  MUSIC.index = ((i % n) + n) % n;
  const t = MUSIC.queue[MUSIC.index];
  if (MUSIC.currentId === t.id) {
    const a = musAudio();
    try { a.currentTime = 0; } catch (e) {}
    const p = a.play();
    if (p && p.catch) p.catch(() => {});
    MUSIC.playing = true;
  } else {
    musStart(t);
  }
  musSave();
  musPaintAll();
}

function musToggle() {
  if (!MUSIC.queue.length) return;
  if (MUSIC.index < 0) return musPlay(0);
  if (!MUSIC.currentId) return musPlay(MUSIC.index);
  const a = musAudio();
  if (a.paused) {
    const p = a.play();
    if (p && p.catch) p.catch(() => {});
  } else {
    a.pause();
  }
}

function musNext(auto) {
  const n = MUSIC.queue.length;
  if (!n) return;
  if (auto && MUSIC.repeat === 2) return musPlay(MUSIC.index);
  if (MUSIC.shuffle && n > 1) {
    let r = MUSIC.index;
    while (r === MUSIC.index) r = Math.floor(Math.random() * n);
    return musPlay(r);
  }
  if (MUSIC.index + 1 < n) return musPlay(MUSIC.index + 1);
  if (auto && MUSIC.repeat === 0) { MUSIC.playing = false; musPaintAll(); return; }
  musPlay(0);
}

function musPrev() {
  const n = MUSIC.queue.length;
  if (!n) return;
  if (MUSIC.index > 0) return musPlay(MUSIC.index - 1);
  musPlay(MUSIC.repeat === 1 ? n - 1 : 0);
}

function musStop() {
  const a = musAudio();
  a.pause();
  a.removeAttribute('src');
  a.load();
  MUSIC.currentId = '';
  MUSIC.playing = false;
}

function musSeekTo(frac) {
  const a = musAudio();
  const d = a.duration;
  if (!d || !isFinite(d)) return;
  a.currentTime = Math.max(0, Math.min(0.995, frac)) * d;
  musPaintSeek();
}

function musRecentPut(t) {
  if (!t || !t.id) return;
  MUSIC.recent = [{
    id: t.id, title: t.title || '', channel: t.channel || '',
    thumb: t.thumb || '', dur: t.dur || 0, link: t.link || ''
  }].concat(MUSIC.recent.filter((x) => x.id !== t.id)).slice(0, 30);
  store.set('aud.recent', MUSIC.recent);
}

function musPlayNext(track) {
  const at = musEnqueue(track);
  if (MUSIC.index < 0) return musPlay(at);
  if (at === MUSIC.index) return;
  const [moved] = MUSIC.queue.splice(at, 1);
  if (at < MUSIC.index) MUSIC.index -= 1;
  MUSIC.queue.splice(MUSIC.index + 1, 0, moved);
  musSave();
}

function musMove(i, dir) {
  const j = i + dir;
  if (i < 0 || j < 0 || i >= MUSIC.queue.length || j >= MUSIC.queue.length) return;
  const [t] = MUSIC.queue.splice(i, 1);
  MUSIC.queue.splice(j, 0, t);
  if (MUSIC.index === i) MUSIC.index = j;
  else if (MUSIC.index === j) MUSIC.index = i;
  musSave();
  musPaintAll();
}

function musSeekBy(delta) {
  const a = musAudio();
  const d = a.duration;
  if (!d || !isFinite(d)) return;
  a.currentTime = Math.max(0, Math.min(d - 0.5, (a.currentTime || 0) + delta));
  musPaintSeek();
}

function musPaintVolIcon() {
  const btn = document.querySelector('#musBar [data-mus="mute"]');
  if (!btn) return;
  const off = MUSIC.muted || MUSIC.vol === 0;
  btn.innerHTML = icon(off ? 'mute' : 'sound');
  btn.setAttribute('aria-pressed', String(off));
  btn.title = off ? 'Unmute' : 'Mute';
}

function musSetVolume(v) {
  MUSIC.vol = Math.max(0, Math.min(1, v));
  const a = musAudio();
  a.volume = MUSIC.vol;
  if (MUSIC.vol > 0 && MUSIC.muted) { MUSIC.muted = false; a.muted = false; }
  store.set('aud.vol', MUSIC.vol);
  store.set('aud.muted', MUSIC.muted);
  musPaintVolIcon();
}

function musSetMuted(on) {
  MUSIC.muted = !!on;
  musAudio().muted = MUSIC.muted;
  store.set('aud.muted', MUSIC.muted);
  musPaintVolIcon();
}

function musTotal(list) {
  return (list || MUSIC.queue).reduce((n, t) => n + (Number(t.dur) || 0), 0);
}

function musEnqueue(track) {
  const at = MUSIC.queue.findIndex((x) => x.id === track.id);
  if (at >= 0) return at;
  MUSIC.queue.push({
    id: track.id, title: track.title || '', channel: track.channel || '',
    thumb: track.thumb || '', dur: track.dur || 0, link: track.link || ''
  });
  musSave();
  return MUSIC.queue.length - 1;
}

/* --- page ------------------------------------------------------------- */
function renderMusic() {
  $('#view').innerHTML = `
    <div class="page-head">
      <div>
        <div class="eyebrow">listen</div>
        <h1 class="page-title">Music</h1>
        <p class="page-sub">Search Audius and stream the whole track — no previews, no clips. The queue keeps playing while you browse.</p>
      </div>
      <span class="chip" id="musChip"></span>
    </div>
    <form class="search-form" id="musForm">
      ${icon('search')}
      <input id="musQuery" value="${esc(MUSIC.query)}" placeholder="Search Audius — track, artist, or genre…" autocomplete="off" spellcheck="false">
      <button class="btn sm" type="submit" id="musSearchBtn">Search</button>
    </form>
    <div class="mus-chips" id="musChips"></div>
    <div class="mus-grid">
      <section class="panel">
        <div class="mus-head">
          <div class="mus-label">Results<small id="musResSub">trending on audius</small></div>
          <div class="mus-acts"><button class="btn sm ghost" id="musTrend" type="button">Trending</button></div>
        </div>
        <div class="mus-list" id="musResults"></div>
      </section>
      <section class="panel">
        <div class="mus-head">
          <div class="mus-label">Queue<small id="musQSub">nothing queued</small></div>
          <div class="mus-acts">
            <button class="btn sm ghost" data-mus="shuffle" title="Shuffle">${icon('shuffle')}</button>
            <button class="btn sm ghost" id="musClear" title="Clear queue">${icon('trash')}</button>
          </div>
        </div>
        <div class="mus-list" id="musQueue"></div>
      </section>
    </div>
    <div class="mus-grid">
      <section class="panel">
        <div class="mus-head">
          <div class="mus-label">Playlists<small>saved on this device</small></div>
          <div class="mus-pl-save">
            <input id="musPlName" placeholder="Name this queue" maxlength="32" autocomplete="off">
            <button class="btn sm" id="musPlSave">${icon('save')} Save</button>
          </div>
        </div>
        <div class="mus-list" id="musPls"></div>
        <div class="mus-pl-foot">
          <button class="btn sm ghost" id="musPlExport">${icon('download')} Export library</button>
          <button class="btn sm ghost" id="musPlImport">${icon('upload')} Import</button>
          <input type="file" id="musPlFile" accept="application/json,.json" hidden>
        </div>
      </section>
      <section class="panel">
        <div class="mus-head">
          <div class="mus-label">Recently played<small>this device</small></div>
          <div class="mus-acts"><button class="btn sm ghost" id="musRecClear" title="Clear history">${icon('trash')}</button></div>
        </div>
        <div class="mus-list" id="musRecent"></div>
      </section>
    </div>
    <div class="mus-spacer"></div>
    <footer class="legal"><span>audio via audius</span><span>queue, playlists and history stay on this device</span></footer>`;

  $('#musForm').onsubmit = (e) => { e.preventDefault(); musSearch($('#musQuery').value); };
  $('#musTrend').onclick = () => { $('#musQuery').value = ''; MUSIC.query = ''; musSearch(''); };
  $('#musClear').onclick = () => {
    if (!MUSIC.queue.length) return;
    MUSIC.queue = [];
    MUSIC.index = -1;
    musStop();
    musSave();
    musPaintAll();
    toast('Queue cleared');
  };
  $('#musPlSave').onclick = () => {
    const name = $('#musPlName').value.trim();
    if (!name) return toast('Give it a name first', 'err');
    if (!MUSIC.queue.length) return toast('Queue is empty', 'err');
    MUSIC.playlists[name] = MUSIC.queue.map((t) => Object.assign({}, t));
    musSave();
    $('#musPlName').value = '';
    musPaintPlaylists();
    toast('Saved “' + name + '”');
  };
  $('#musPlExport').onclick = () => musExportLibrary();
  $('#musPlImport').onclick = () => { const f = $('#musPlFile'); if (f) f.click(); };
  $('#musPlFile').onchange = (e) => {
    const file = e.target.files && e.target.files[0];
    if (file) musImportLibrary(file);
    e.target.value = '';
  };
  $('#musRecClear').onclick = () => {
    if (!MUSIC.recent.length) return toast('Nothing played yet', 'err');
    MUSIC.recent = [];
    musSave();
    musPaintRecent();
    toast('History cleared');
  };
  musPaintChips();
  musPaintResults();
  musPaintAll();
  if (!MUSIC.results && !MUSIC.busy) musSearch(MUSIC.query || '');
}

/* --- delegated row actions -------------------------------------------- */
document.addEventListener('click', (e) => {
  const el = e.target && e.target.closest ? e.target : null;
  if (!el) return;
  const mr = el.closest('[data-mract]');
  if (mr) {
    const item = MUSIC.results && MUSIC.results[Number(mr.dataset.mr)];
    if (!item) return;
    const act = mr.dataset.mract;
    if (act === 'queue') { musEnqueue(item); musPaintAll(); toast('Queued'); }
    else if (act === 'next') { musPlayNext(item); musPaintAll(); toast('Playing next'); }
    else musPlay(musEnqueue(item));
    return;
  }
  const rec = el.closest('[data-mrec]');
  if (rec) {
    const t = MUSIC.recent[Number(rec.dataset.mrec)];
    if (!t) return;
    musPlay(musEnqueue(t));
    return;
  }
  const del = el.closest('[data-mqdel]');
  if (del) {
    const i = Number(del.dataset.mqdel);
    const wasCurrent = i === MUSIC.index;
    MUSIC.queue.splice(i, 1);
    if (wasCurrent) { MUSIC.index = -1; musStop(); }
    else if (i < MUSIC.index) MUSIC.index -= 1;
    musSave();
    musPaintAll();
    return;
  }
  const mv = el.closest('[data-mqmove]');
  if (mv) { musMove(Number(mv.dataset.mqmove), Number(mv.dataset.mqdir)); return; }
  const mq = el.closest('[data-mq]');
  if (mq) { musPlay(Number(mq.dataset.mq)); return; }
  const pl = el.closest('[data-mplact]');
  if (pl) {
    const name = pl.dataset.mpl;
    const list = MUSIC.playlists[name] || [];
    const act = pl.dataset.mplact;
    if (act === 'play') {
      if (!list.length) return toast('That playlist is empty', 'err');
      MUSIC.queue = list.map((t) => Object.assign({}, t));
      MUSIC.index = -1;
      musSave();
      musPlay(0);
    } else if (act === 'shuffle') {
      if (!list.length) return toast('That playlist is empty', 'err');
      MUSIC.queue = ytShuffle(list).map((t) => Object.assign({}, t));
      MUSIC.index = -1;
      MUSIC.shuffle = true;
      musSave();
      musPlay(0);
    } else if (act === 'rename') {
      musRenamePlaylist(name);
    } else if (act === 'del') {
      delete MUSIC.playlists[name];
      musSave();
      musPaintPlaylists();
      toast('Deleted “' + name + '”');
    }
    return;
  }
  const chip = el.closest('[data-mgenre],[data-mtime]');
  if (chip) {
    if (chip.dataset.mgenre != null) MUSIC.genre = chip.dataset.mgenre;
    if (chip.dataset.mtime != null) MUSIC.time = chip.dataset.mtime;
    MUSIC.query = '';
    const q = $('#musQuery');
    if (q) q.value = '';
    musPaintChips();
    musSearch('');
    return;
  }
  const mus = el.closest('[data-mus]');
  if (!mus) return;
  const act = mus.dataset.mus;
  if (act === 'prev') musPrev();
  else if (act === 'next') musNext(false);
  else if (act === 'play') musToggle();
  else if (act === 'mute') musSetMuted(!MUSIC.muted);
  else if (act === 'shuffle') { MUSIC.shuffle = !MUSIC.shuffle; musSave(); musPaintAll(); }
  else if (act === 'repeat') { MUSIC.repeat = (MUSIC.repeat + 1) % 3; musSave(); musPaintAll(); }
  else if (act === 'open') goHash('#/music');
});

/* --- library ---------------------------------------------------------- */
const MUSIC_GENRES = ['', 'Electronic', 'Hip-Hop/R&B', 'Lo-Fi', 'Rock', 'Pop', 'House', 'Ambient', 'Jazz', 'Soundtrack'];
const MUSIC_TIMES = [['week', 'Week'], ['month', 'Month'], ['allTime', 'All time']];

function musPaintChips() {
  const box = $('#musChips');
  if (!box) return;
  box.innerHTML = `
    <div class="mus-chip-row">
      ${MUSIC_GENRES.map((g) => `<button class="mus-chip" data-mgenre="${esc(g)}" aria-pressed="${MUSIC.genre === g}">${g ? esc(g) : 'All genres'}</button>`).join('')}
    </div>
    <div class="mus-chip-row">
      ${MUSIC_TIMES.map(([id, label]) => `<button class="mus-chip" data-mtime="${id}" aria-pressed="${MUSIC.time === id}">${esc(label)}</button>`).join('')}
    </div>`;
}

function musExportLibrary() {
  const payload = {
    app: 'fluxus',
    kind: 'music-library',
    savedAt: new Date().toISOString(),
    queue: MUSIC.queue,
    playlists: MUSIC.playlists,
    recent: MUSIC.recent
  };
  download('fluxus-music-library.json', JSON.stringify(payload, null, 2));
  toast('Exported fluxus-music-library.json');
}

function musImportLibrary(file) {
  const reader = new FileReader();
  reader.onload = () => {
    let data;
    try { data = JSON.parse(String(reader.result)); }
    catch (e) { return toast('That file is not JSON', 'err'); }
    const clean = (t) => t && t.id && (t.title || t.channel);
    const queue = Array.isArray(data.queue) ? data.queue.filter(clean) : [];
    const recent = Array.isArray(data.recent) ? data.recent.filter(clean) : [];
    const lists = data.playlists && typeof data.playlists === 'object' ? data.playlists : {};
    const added = Object.keys(lists).filter((k) => {
      if (!Array.isArray(lists[k])) return false;
      MUSIC.playlists[k] = lists[k].filter(clean);
      return true;
    });
    if (queue.length) {
      musStop();
      MUSIC.queue = queue;
      MUSIC.index = 0;
    }
    if (recent.length) MUSIC.recent = recent.slice(0, 30);
    if (!queue.length && !added.length) return toast('Nothing to import in that file', 'err');
    musSave();
    renderMusic();
    toast('Imported ' + added.length + ' playlist' + (added.length === 1 ? '' : 's') + (queue.length ? ' and ' + queue.length + ' queued' : ''));
  };
  reader.readAsText(file);
}

function musRenamePlaylist(name) {
  openModal({
    title: 'Rename playlist',
    body: `<label class="hint" for="musPlNew">New name for “${esc(name)}”</label>
      <input id="musPlNew" class="mus-rename" value="${esc(name)}" maxlength="32" autocomplete="off">`,
    footer: `<button class="btn sm ghost" data-close>Cancel</button><button class="btn sm" id="musPlGo">Rename</button>`,
    onMount: (wrap) => {
      const input = wrap.querySelector('#musPlNew');
      const go = () => {
        const next = input.value.trim();
        if (!next) return toast('Give it a name first', 'err');
        if (next === name) { closeModal(); return; }
        MUSIC.playlists[next] = MUSIC.playlists[name];
        delete MUSIC.playlists[name];
        musSave();
        closeModal();
        musPaintPlaylists();
        toast('Renamed to “' + next + '”');
      };
      wrap.querySelector('#musPlGo').onclick = go;
      input.addEventListener('keydown', (ev) => { if (ev.key === 'Enter') { ev.preventDefault(); go(); } });
      setTimeout(() => { input.focus(); input.select(); }, 30);
    }
  });
}

/* --- painting --------------------------------------------------------- */
function musPaintAll() {
  musPaintQueue();
  musPaintBar();
  musPaintPlaylists();
  musPaintRecent();
  musPaintMini();
}

const musArt = (t, cls) => (t && t.thumb
  ? '<img class="mus-art ' + cls + '" loading="lazy" src="' + esc(t.thumb) + '" alt="">'
  : '<span class="mus-art ' + cls + '"></span>');

function musPaintResults() {
  const box = $('#musResults');
  const sub = $('#musResSub');
  const btn = $('#musSearchBtn');
  const chip = $('#musChip');
  if (btn) btn.textContent = MUSIC.busy ? 'Searching…' : 'Search';
  if (sub) {
    sub.textContent = MUSIC.busy ? 'searching…'
      : MUSIC.results ? MUSIC.results.length + ' track' + (MUSIC.results.length === 1 ? '' : 's')
      : (MUSIC.query ? 'search' : 'trending \u00b7 ' + (MUSIC.genre || 'all genres') + ' \u00b7 ' + MUSIC.time);
  }
  if (chip && !MUSIC.queue.length) chip.textContent = MUSIC.results ? MUSIC.results.length + ' found' : 'audius';
  if (!box) return;
  if (MUSIC.busy) { box.innerHTML = '<div class="mus-empty">searching audius…</div>'; return; }
  if (MUSIC.error) { box.innerHTML = '<div class="mus-empty">' + esc(MUSIC.error) + '</div>'; return; }
  if (!MUSIC.results) { box.innerHTML = '<div class="mus-empty">search a track, an artist, or hit trending</div>'; return; }
  if (!MUSIC.results.length) { box.innerHTML = '<div class="mus-empty">nothing matched that</div>'; return; }
  box.innerHTML = MUSIC.results.map((t, i) => `
    <div class="mus-row" data-mr="${i}" data-mract="play" role="button" tabindex="0" title="Play now">
      ${musArt(t, '')}
      <div class="mus-meta"><b>${esc(t.title)}</b><span>${esc(t.channel)}${t.dur ? ' · ' + musClock(t.dur) : ''}</span></div>
      <div class="mus-acts">
        <button class="mus-ico" data-mract="play" data-mr="${i}" title="Play now">${icon('play')}</button>
        <button class="mus-ico" data-mract="next" data-mr="${i}" title="Play next">${icon('next')}</button>
        <button class="mus-ico" data-mract="queue" data-mr="${i}" title="Add to queue">${icon('plus')}</button>
      </div>
    </div>`).join('');
}

function musPaintQueue() {
  const box = $('#musQueue');
  const sub = $('#musQSub');
  const chip = $('#musChip');
  if (sub) {
    const total = musTotal();
    sub.textContent = MUSIC.queue.length
      ? MUSIC.queue.length + ' track' + (MUSIC.queue.length === 1 ? '' : 's') + (total ? ' \u00b7 ' + musClock(total) : '')
      : 'nothing queued';
  }
  if (chip && MUSIC.queue.length) chip.textContent = MUSIC.queue.length + ' queued';
  if (!box) return;
  if (!MUSIC.queue.length) { box.innerHTML = '<div class="mus-empty">empty — add something from the results</div>'; return; }
  box.innerHTML = MUSIC.queue.map((t, i) => {
    const on = i === MUSIC.index;
    return `<div class="mus-row${on ? ' on' : ''}" data-mq="${i}">
      <span class="mus-idx">${on ? (MUSIC.playing ? '&#9654;' : '&#10073;&#10073;') : i + 1}</span>
      ${musArt(t, '')}
      <div class="mus-meta"><b>${esc(t.title)}</b><span>${esc(t.channel)}${t.dur ? ' · ' + musClock(t.dur) : ''}</span></div>
      <div class="mus-acts">
        <button class="mus-ico" data-mqmove="${i}" data-mqdir="-1" title="Move up"${i === 0 ? ' disabled' : ''}>${icon('up')}</button>
        <button class="mus-ico" data-mqmove="${i}" data-mqdir="1" title="Move down"${i === MUSIC.queue.length - 1 ? ' disabled' : ''}>${icon('down')}</button>
        <button class="mus-ico" data-mqdel="${i}" title="Remove">${icon('close')}</button>
      </div>
    </div>`;
  }).join('');
}

function musPaintBar() {
  const bar = $('#musBar');
  if (!bar) return;
  bar.hidden = !musOnPage();
  if (bar.hidden) return;
  const t = MUSIC.queue[MUSIC.index];
  bar.innerHTML = `
    ${musArt(t, 'lg')}
    <div class="mus-meta"><b>${esc(t ? t.title : 'Nothing playing')}</b><span>${esc(t ? t.channel : 'search to start')}</span></div>
    <div class="mus-seek">
      <span class="mus-time" id="musNow">0:00</span>
      <div class="mus-track" id="musTrack"><i id="musFill"></i></div>
      <span class="mus-time" id="musLen">${musClock(t ? t.dur : 0)}</span>
    </div>
    <div class="mus-ctrl">
      <button class="mus-ico" data-mus="shuffle" aria-pressed="${MUSIC.shuffle}" title="Shuffle">${icon('shuffle')}</button>
      <button class="mus-ico" data-mus="prev" title="Previous">${icon('prev')}</button>
      <button class="mus-ico big" data-mus="play" title="${MUSIC.playing ? 'Pause' : 'Play'}">${icon(MUSIC.playing ? 'pause' : 'play')}</button>
      <button class="mus-ico" data-mus="next" title="Next">${icon('next')}</button>
      <button class="mus-ico" data-mus="repeat" aria-pressed="${MUSIC.repeat > 0}" title="Repeat: ${['off', 'all', 'one'][MUSIC.repeat]}">${icon('repeat')}${MUSIC.repeat === 2 ? '<i class="mus-one">1</i>' : ''}</button>
    </div>
    <div class="mus-vol">
      <button class="mus-ico" data-mus="mute" aria-pressed="${MUSIC.muted || MUSIC.vol === 0}" title="${MUSIC.muted || MUSIC.vol === 0 ? 'Unmute' : 'Mute'}">${icon(MUSIC.muted || MUSIC.vol === 0 ? 'mute' : 'sound')}</button>
      <input id="musVol" type="range" min="0" max="100" step="1" value="${Math.round(MUSIC.vol * 100)}" aria-label="Volume" title="Volume">
    </div>`;
  const track = $('#musTrack');
  if (track) {
    const seek = (e) => {
      const r = track.getBoundingClientRect();
      if (!r.width) return;
      musSeekTo((e.clientX - r.left) / r.width);
    };
    track.addEventListener('pointerdown', seek);
    track.addEventListener('click', seek);
  }
  const vol = $('#musVol');
  if (vol) vol.oninput = () => musSetVolume(Number(vol.value) / 100);
  musPaintSeek();
}

function musPaintSeek() {
  const fill = $('#musFill');
  if (!fill) return;
  const a = document.getElementById('musAudio');
  const now = $('#musNow');
  const len = $('#musLen');
  const live = a && isFinite(a.duration) && a.duration > 0 ? a.duration : 0;
  const total = live || (MUSIC.queue[MUSIC.index] || {}).dur || 0;
  const pos = a ? a.currentTime || 0 : 0;
  fill.style.width = (total ? Math.min(1, pos / total) * 100 : 0).toFixed(2) + '%';
  if (now) now.textContent = musClock(pos);
  if (len) len.textContent = musClock(total);
}

function musPaintPlaylists() {
  const box = $('#musPls');
  if (!box) return;
  const names = Object.keys(MUSIC.playlists);
  if (!names.length) { box.innerHTML = '<div class="mus-empty">no playlists yet — save the queue to make one</div>'; return; }
  box.innerHTML = names.map((n) => {
    const list = MUSIC.playlists[n] || [];
    const total = musTotal(list);
    const key = esc(n);
    return `<div class="mus-row">
      <div class="mus-meta"><b>${key}</b><span>${list.length} track${list.length === 1 ? '' : 's'}${total ? ' \u00b7 ' + musClock(total) : ''}</span></div>
      <div class="mus-acts">
        <button class="mus-ico" data-mplact="play" data-mpl="${key}" title="Load and play">${icon('play')}</button>
        <button class="mus-ico" data-mplact="shuffle" data-mpl="${key}" title="Shuffle play">${icon('shuffle')}</button>
        <button class="btn sm ghost" data-mplact="rename" data-mpl="${key}" title="Rename">Rename</button>
        <button class="mus-ico" data-mplact="del" data-mpl="${key}" title="Delete">${icon('trash')}</button>
      </div>
    </div>`;
  }).join('');
}

function musPaintRecent() {
  const box = $('#musRecent');
  if (!box) return;
  if (!MUSIC.recent.length) {
    box.innerHTML = '<div class="mus-empty">nothing played yet \u2014 the last 30 tracks land here</div>';
    return;
  }
  box.innerHTML = MUSIC.recent.slice(0, 12).map((t, i) => `
    <div class="mus-row" data-mrec="${i}" role="button" tabindex="0">
      ${musArt(t, '')}
      <div class="mus-meta"><b>${esc(t.title || 'untitled')}</b><span>${esc(t.channel || 'audius')}${t.dur ? ' \u00b7 ' + musClock(t.dur) : ''}</span></div>
      <div class="mus-acts"><button class="mus-ico" title="Play again">${icon('play')}</button></div>
    </div>`).join('');
}

/* --- mini player ------------------------------------------------------ */
function musMiniMount() {
  if (!$('#musBar')) {
    const bar = document.createElement('div');
    bar.id = 'musBar';
    bar.hidden = true;
    document.body.appendChild(bar);
  }
  if ($('#musMini')) return;
  const el = document.createElement('div');
  el.id = 'musMini';
  el.hidden = true;
  el.innerHTML = `
    <img id="musMiniArt" class="mus-art" alt="">
    <div class="mus-mini-meta"><b id="musMiniTitle">—</b><span id="musMiniSub">—</span></div>
    <div class="mus-mini-ctrl">
      <button class="mus-ico" data-mus="prev" title="Previous">${icon('prev')}</button>
      <button class="mus-ico" data-mus="play" title="Play or pause">${icon('play')}</button>
      <button class="mus-ico" data-mus="next" title="Next">${icon('next')}</button>
    </div>`;
  el.addEventListener('click', (e) => {
    if (e.target.closest('.mus-mini-ctrl')) return;
    goHash('#/music');
  });
  document.body.appendChild(el);
}

function musPaintMini() {
  const el = $('#musMini');
  if (!el) return;
  const t = MUSIC.queue[MUSIC.index];
  const show = !!t && !musOnPage();
  el.hidden = !show;
  if (!show) return;
  const art = $('#musMiniArt');
  if (t.thumb) { art.src = t.thumb; art.hidden = false; } else { art.removeAttribute('src'); art.hidden = true; }
  $('#musMiniTitle').textContent = t.title || 'untitled';
  $('#musMiniSub').textContent = (t.channel || 'audius') + ' · ' + (MUSIC.playing ? 'playing' : 'paused');
  const play = el.querySelector('[data-mus="play"]');
  if (play) play.innerHTML = icon(MUSIC.playing ? 'pause' : 'play');
}

/* --- search ----------------------------------------------------------- */
async function musSearch(raw) {
  const q = String(raw || '').trim();
  MUSIC.query = q;
  MUSIC.busy = true;
  MUSIC.error = '';
  MUSIC.results = null;
  musPaintResults();
  const token = state.token;
  let list = null;
  try { list = q ? await audiusSearch(q) : await audiusTrending(); }
  catch (err) { list = null; }
  if (token !== state.token) return;
  MUSIC.busy = false;
  if (!list) MUSIC.error = 'audius is not answering — check the connection and try again';
  else MUSIC.results = list;
  musPaintResults();
}

/* ================= fmhy ================= */
let FMHY_DOC = null;
let FMHY_ITEMS = null;

async function fmhyLoad() {
  if (FMHY_DOC) return FMHY_DOC;
  const res = await fetch('fmhy.json');
  if (!res.ok) throw new Error('the wiki payload did not load (' + res.status + ')');
  FMHY_DOC = await res.json();
  return FMHY_DOC;
}

// The wiki is written in a small markdown subset: ***, headings, "* " bullets,
// **bold**, `code` and [text](url). Anything else is passed through as text.
function fmhyInline(src) {
  const stash = [];
  const keep = (html) => { stash.push(html); return '\u0001' + (stash.length - 1) + '\u0001'; };
  let out = esc(src);
  out = out.replace(/\[([^\]]*)\]\((https?:\/\/[^\s)]+)\)/g, (m, t, u) =>
    keep('<a href="' + u.replace(/"/g, '%22') + '" target="_blank" rel="noopener noreferrer">' + t + '</a>'));
  out = out.replace(/`([^`]+)`/g, (m, c) => keep('<code>' + c + '</code>'));
  out = out.replace(/\*\*([^*]+)\*\*/g, '<b>$1</b>');
  out = out.replace(/(^|[\s(])\*([^*\n]+)\*/g, '$1<i>$2</i>');
  out = out.replace(/~~([^~]+)~~/g, '<s>$1</s>');
  return out.replace(/\u0001(\d+)\u0001/g, (m, i) => stash[+i]);
}

function fmhyMd(md) {
  const out = [];
  let open = false;
  const closeList = () => { if (open) { out.push('</ul>'); open = false; } };
  for (const raw of md.split('\n')) {
    const line = raw.trim();
    if (!line) { closeList(); continue; }
    if (/^\*{3,}$/.test(line)) { closeList(); out.push('<hr>'); continue; }
    const head = line.match(/^(#{1,4})\s+(.*)$/);
    if (head) {
      closeList();
      const lvl = Math.min(5, head[1].length + 1);
      out.push('<h' + lvl + '>' + fmhyInline(head[2]) + '</h' + lvl + '>');
      continue;
    }
    if (/^[*-]\s+/.test(line)) {
      if (!open) { out.push('<ul>'); open = true; }
      out.push('<li>' + fmhyInline(line.replace(/^[*-]\s+/, '')) + '</li>');
      continue;
    }
    closeList();
    out.push('<p>' + fmhyInline(line) + '</p>');
  }
  closeList();
  return out.join('');
}

function fmhyItems(doc) {
  if (FMHY_ITEMS) return FMHY_ITEMS;
  const out = [];
  doc.forEach((page) => {
    page.md.split('\n').forEach((line) => {
      const l = line.trim();
      if (l.slice(0, 2) !== '* ') return;
      const m = l.match(/\[([^\]]+)\]\((https?:\/\/[^\s)]+)\)/);
      if (!m) return;
      const name = m[1].replace(/\*\*/g, '');
      out.push({ n: name, u: m[2], p: page.t, s: (name + ' ' + m[2]).toLowerCase() });
    });
  });
  FMHY_ITEMS = out;
  return out;
}

async function renderFmhy(want) {
  const f = CONFIG.fmhy;
  const token = state.token;
  const sel = f.pages.some((x) => x.i === want) ? want : f.pages[0].i;
  $('#view').innerHTML = `
    <div class="page-head">
      <div>
        <div class="eyebrow">index</div>
        <h1 class="page-title">FMHY</h1>
        <p class="page-sub">${esc(f.desc)}</p>
      </div>
      <span class="chip" id="fmhyCount">unpacking…</span>
    </div>
    <div class="fmhy-quick">
      ${f.quick.map((q) => `<a class="btn sm" href="${esc(q.u)}" target="_blank" rel="noopener noreferrer" title="${esc(q.d)}">${esc(q.n)}</a>`).join('')}
    </div>
    <div class="search-wrap" style="margin:0 0 14px">
      ${icon('search')}
      <input id="fmhyFilter" type="search" placeholder="Search every link in the wiki…" autocomplete="off" spellcheck="false">
    </div>
    <div class="fmhy-tabs" id="fmhyTabs">
      ${f.pages.map((x) => `<button class="fmhy-tab" data-page="${esc(x.i)}" aria-selected="false"><span aria-hidden="true">${x.e}</span>${esc(x.t)}</button>`).join('')}
    </div>
    <div id="fmhyResults" hidden></div>
    <article class="fmhy-doc" id="fmhyDoc" data-flux-off><p class="fmhy-load">unpacking the wiki…</p></article>
    <div class="fmhy-legend">
      ${f.legend.map(([e, t]) => `<span><b>${e}</b>${esc(t)}</span>`).join('')}
    </div>
    <footer class="legal">
      <span>mirrored from the <a href="${esc(f.source)}" target="_blank" rel="noopener noreferrer">fmhy wiki</a></span>
      <span>links open in a new tab</span>
    </footer>`;

  let doc;
  try { doc = await fmhyLoad(); }
  catch (err) {
    const box = $('#fmhyDoc');
    if (box) box.innerHTML = `<div class="empty">WIKI DID NOT UNPACK<br><br>${esc(err.message || 'unknown error')}<br><br>
      <a class="btn sm" href="${esc(f.source)}" target="_blank" rel="noopener noreferrer">open it on github</a></div>`;
    return;
  }
  if (token !== state.token) return;

  const tabs = $('#fmhyTabs');
  const docEl = $('#fmhyDoc');
  const results = $('#fmhyResults');
  const input = $('#fmhyFilter');
  const count = $('#fmhyCount');
  const items = fmhyItems(doc);
  if (count) count.textContent = items.length.toLocaleString() + ' links · ' + doc.length + ' pages';

  const showPage = (id, scroll) => {
    const page = doc.find((x) => x.i === id) || doc[0];
    results.hidden = true;
    docEl.hidden = false;
    docEl.innerHTML = fmhyMd(page.md);
    tabs.querySelectorAll('[data-page]').forEach((b) => b.setAttribute('aria-selected', String(b.dataset.page === page.i)));
    if (scroll) {
      const y = tabs.getBoundingClientRect().top + window.scrollY - 14;
      window.scrollTo({ top: Math.max(0, y), behavior: 'smooth' });
    }
  };
  showPage(sel, false);

  tabs.onclick = (e) => {
    const btn = e.target.closest('[data-page]');
    if (!btn) return;
    if (input) input.value = '';
    showPage(btn.dataset.page, true);
  };

  if (input) input.oninput = () => {
    const q = input.value.trim().toLowerCase();
    if (q.length < 2) {
      results.hidden = true;
      docEl.hidden = false;
      return;
    }
    const hits = [];
    for (const it of items) {
      if (it.s.indexOf(q) === -1) continue;
      hits.push(it);
      if (hits.length >= 120) break;
    }
    docEl.hidden = true;
    results.hidden = false;
    results.innerHTML = hits.length
      ? `<div class="fmhy-hits">${hits.map((it) => `<a class="fmhy-hit" href="${esc(it.u)}" target="_blank" rel="noopener noreferrer"><b>${esc(it.n)}</b><span>${esc(it.p)}</span></a>`).join('')}</div>`
      : '<div class="empty">NO LINK MATCHES THAT<br><br>try a shorter word</div>';
  };
}

const FUN_TOOLS = [
  {
    id: 'jikan',
    name: 'Jikan',
    hash: '#/jikan',
    desc: 'Unofficial MyAnimeList data — top anime, top manga and character rankings. Click extra for the API.'
  }
];

async function renderTools() {
  const token = state.token;
  $('#view').innerHTML = `
    <div class="page-head">
      <div>
        <div class="eyebrow">utilities</div>
        <h1 class="page-title">Tools</h1>
        <p class="page-sub">${esc(CONFIG.tools.desc)}</p>
      </div>
      <span class="chip" id="toolCount">loading…</span>
    </div>
    <div class="section-label">fun tools <span class="n">click extra to open</span></div>
    <div class="tool-grid">${FUN_TOOLS.map((t) => `
      <button class="tool-card fun" data-fun="${esc(t.id)}" title="${esc(t.name)}">
        <span class="tc-art tc-art-pix"><b>${esc(t.name.slice(0, 3).toUpperCase())}</b></span>
        <span class="tc-body">
          <span class="tc-name">${esc(t.name)}</span>
          <span class="tc-desc">${esc(t.desc)}</span>
          <span class="tc-open">extra &#8594;</span>
        </span>
      </button>`).join('')}</div>
    <div class="section-label">cdn tools <span class="n" id="toolLabel">loading…</span></div>
    <div id="toolGrid">${skeletonGrid(6)}</div>
    <footer class="legal"><span>${esc(CONFIG.tools.name)}</span><span>fun tools run in the page &middot; cdn tools stream from cdn</span></footer>`;

  $$('#view [data-fun]').forEach((el) => {
    const t = FUN_TOOLS.find((x) => x.id === el.dataset.fun);
    if (t) el.onclick = () => goHash(t.hash);
  });

  const grid = $('#toolGrid');
  const label = $('#toolLabel');
  const chip = $('#toolCount');
  let tools = [];
  try {
    tools = await getStashGames(CONFIG.tools);
  } catch (err) {
    if (token !== state.token || !grid || !document.body.contains(grid)) return;
    if (label) label.textContent = 'cdn offline';
    if (chip) chip.textContent = FUN_TOOLS.length + ' fun';
    grid.innerHTML = `<div class="empty">CDN DID NOT ANSWER<br><br>${esc(err.message || 'network error')}<br><br>
      <button class="btn sm" data-retry>Retry</button></div>`;
    const retry = $('[data-retry]', grid);
    if (retry) retry.onclick = () => { STASH_MEM.delete(CONFIG.tools.id); store.del(CACHE_TAG + CONFIG.tools.id); renderTools(); };
    return;
  }
  if (token !== state.token || !grid || !document.body.contains(grid)) return;
  if (label) label.textContent = tools.length + ' tools';
  if (chip) chip.textContent = tools.length + ' cdn · ' + FUN_TOOLS.length + ' fun';
  grid.innerHTML = `<div class="tool-grid">${tools.map((t) => `
    <button class="tool-card" data-tool="${esc(t.id)}" title="${esc(t.name)}">
      <span class="tc-art">${t.cover ? `<img loading="lazy" src="${esc(t.cover)}" alt="">` : ''}</span>
      <span class="tc-body">
        <span class="tc-name">${esc(t.name)}</span>
        <span class="tc-desc">${esc(t.desc || 'opens in the arcade shell')}</span>
        <span class="tc-open">open &#8594;</span>
      </span>
    </button>`).join('')}</div>`;
  $$('#toolGrid [data-tool]').forEach((el) => {
    el.onclick = () => { goHash(gameHref(CONFIG.tools.id, el.dataset.tool)); };
  });
}

/* ================= jikan (myanimelist) ================= */
const JIKAN = {
  mode: 'anime', query: '', path: '', items: null, busy: false, error: '', cache: {}
};

const JIKAN_MODES = [['anime', 'Anime'], ['manga', 'Manga'], ['character', 'Characters']];

/* Jikan allows 3 requests a second: chain them and keep a 10 minute cache. */
let jikanChain = Promise.resolve();
let jikanAt = 0;

function jikanFetch(path) {
  const url = 'https://api.jikan.moe/v4' + path;
  const hit = JIKAN.cache[url];
  if (hit && Date.now() - hit.t < 600000) return Promise.resolve(hit.data);
  const run = async () => {
    const gap = 420 - (Date.now() - jikanAt);
    if (gap > 0) await new Promise((r) => setTimeout(r, gap));
    jikanAt = Date.now();
    let res;
    const ctl = new AbortController();
    const timer = setTimeout(() => ctl.abort(), 15000);
    try { res = await fetch(url, { headers: { Accept: 'application/json' }, signal: ctl.signal }); }
    catch (err) {
      throw new Error(err && err.name === 'AbortError'
        ? 'jikan took too long to answer'
        : 'jikan did not answer — network blocked or offline');
    }
    finally { clearTimeout(timer); }
    if (res.status === 429) throw new Error('jikan rate limit — wait a few seconds');
    if (!res.ok) throw new Error('jikan answered ' + res.status);
    let json = null;
    try { json = await res.json(); } catch (err) { json = null; }
    if (!json || !Array.isArray(json.data)) throw new Error('jikan sent something odd');
    JIKAN.cache[url] = { t: Date.now(), data: json.data };
    return json.data;
  };
  const next = jikanChain.then(run, run);
  jikanChain = next.catch(() => {});
  return next;
}

function jikanPath() {
  const q = JIKAN.query.trim();
  if (!q) {
    if (JIKAN.mode === 'manga') return '/top/manga?limit=24';
    if (JIKAN.mode === 'character') return '/top/characters?limit=24';
    return '/top/anime?limit=24';
  }
  const kind = JIKAN.mode === 'character' ? 'characters' : JIKAN.mode;
  return '/' + kind + '?q=' + encodeURIComponent(q) + '&limit=24' + (kind === 'characters' ? '' : '&sfw');
}

function jikanItem(raw, mode) {
  if (!raw || !raw.mal_id) return null;
  const shots = raw.images || {};
  const best = shots.webp || shots.jpg || {};
  const jpg = shots.jpg || {};
  const aired = raw.aired && raw.aired.prop && raw.aired.prop.from;
  const published = raw.published && raw.published.prop && raw.published.prop.from;
  const title = raw.title || raw.title_english || raw.name || 'untitled';
  return {
    id: raw.mal_id,
    title,
    img: best.large_image_url || best.image_url || jpg.large_image_url || jpg.image_url || '',
    score: Number(raw.score) || 0,
    rank: Number(raw.rank) || 0,
    members: Number(raw.members) || 0,
    favorites: Number(raw.favorites) || 0,
    kind: raw.type || (mode === 'character' ? 'character' : ''),
    eps: Number(raw.episodes) || 0,
    chaps: Number(raw.chapters) || 0,
    year: (aired && aired.year) || raw.year || (published && published.year) || 0,
    status: raw.status || '',
    synopsis: String(raw.synopsis || raw.about || '').replace(/\s+/g, ' ').trim(),
    genres: (Array.isArray(raw.genres) ? raw.genres : []).map((g) => g && g.name).filter(Boolean).slice(0, 5),
    url: raw.url || ('https://myanimelist.net/' + (mode === 'character' ? 'character' : mode) + '/' + raw.mal_id)
  };
}

function jikanMeta(it) {
  const bits = [];
  if (it.score) bits.push('★ ' + it.score.toFixed(2));
  if (it.rank) bits.push('#' + it.rank);
  if (it.eps) bits.push(it.eps + ' ep');
  if (it.chaps) bits.push(it.chaps + ' ch');
  if (it.year) bits.push(String(it.year));
  if (it.kind) bits.push(it.kind);
  if (!it.score && it.favorites) bits.push(fmt(it.favorites) + ' favs');
  return bits.join(' · ');
}

function jikanLabel() {
  const q = JIKAN.query.trim();
  if (q) return 'results for “' + q + '”';
  if (JIKAN.mode === 'manga') return 'top manga';
  if (JIKAN.mode === 'character') return 'top characters';
  return 'top anime';
}

function renderJikan() {
  $('#view').innerHTML = `
    <div class="page-head">
      <div>
        <div class="eyebrow">fun tools</div>
        <h1 class="page-title">Jikan</h1>
        <p class="page-sub">Unofficial MyAnimeList data from api.jikan.moe — top anime, top manga and character rankings. No key, no sign-in.</p>
      </div>
      <span class="chip" id="jkChip">mal &middot; unofficial</span>
    </div>
    <form class="search-form" id="jkForm">
      ${icon('search')}
      <input id="jkQuery" value="${esc(JIKAN.query)}" placeholder="Search anime, manga or characters — leave it empty for the top list…" autocomplete="off" spellcheck="false">
      <button class="btn sm" type="submit">Search</button>
    </form>
    <div class="tabs" id="jkTabs" role="tablist">
      ${JIKAN_MODES.map(([k, l]) => `<button class="tab" role="tab" data-jkmode="${k}" aria-selected="${JIKAN.mode === k}">${l}</button>`).join('')}
    </div>
    <div id="jkBody"></div>
    <footer class="legal"><span>data via jikan.moe</span><span>unofficial myanimelist api</span></footer>`;

  $('#jkForm').onsubmit = (e) => {
    e.preventDefault();
    JIKAN.query = $('#jkQuery').value.trim();
    jikanLoad();
  };
  $$('#jkTabs [data-jkmode]').forEach((b) => {
    b.onclick = () => {
      if (JIKAN.mode === b.dataset.jkmode) return;
      JIKAN.mode = b.dataset.jkmode;
      jikanLoad();
    };
  });
  jikanLoad();
}

async function jikanLoad() {
  const path = jikanPath();
  if (JIKAN.path === path && JIKAN.items && !JIKAN.error) { jikanPaint(); return; }
  const token = state.token;
  JIKAN.path = path;
  JIKAN.busy = true;
  JIKAN.error = '';
  JIKAN.items = null;
  jikanPaint();
  let data = null;
  try { data = await jikanFetch(path); }
  catch (err) { JIKAN.error = (err && err.message) || 'request failed'; }
  if (token !== state.token) return;
  JIKAN.busy = false;
  if (data) JIKAN.items = data.map((x) => jikanItem(x, JIKAN.mode)).filter(Boolean);
  jikanPaint();
}

function jikanPaint() {
  const body = $('#jkBody');
  if (!body) return;
  $$('#jkTabs [data-jkmode]').forEach((b) => b.setAttribute('aria-selected', String(b.dataset.jkmode === JIKAN.mode)));
  const chip = $('#jkChip');
  if (chip) chip.textContent = JIKAN.items ? JIKAN.items.length + ' entries' : 'mal · unofficial';
  if (JIKAN.busy) { body.innerHTML = '<div class="empty">asking jikan…</div>'; return; }
  if (JIKAN.error) {
    body.innerHTML = `<div class="empty">${esc(JIKAN.error)}<br><br><button class="btn sm" data-jkretry>Try again</button></div>`;
    const retry = $('[data-jkretry]', body);
    if (retry) retry.onclick = () => { JIKAN.path = ''; jikanLoad(); };
    return;
  }
  if (!JIKAN.items) { body.innerHTML = '<div class="empty">nothing loaded yet</div>'; return; }
  if (!JIKAN.items.length) { body.innerHTML = '<div class="empty">nothing matched that</div>'; return; }
  body.innerHTML = `
    <div class="jk-head"><b>${esc(jikanLabel())}</b><span>${JIKAN.items.length} entries</span></div>
    <div class="jk-grid">${JIKAN.items.map((it, i) => `
      <button class="jk-card" data-jk="${i}">
        <span class="jk-poster">${it.img
          ? `<img loading="lazy" src="${esc(it.img)}" alt="">`
          : `<span>${esc(String(it.title).slice(0, 2).toUpperCase())}</span>`}</span>
        <span class="jk-info">
          <b>${esc(it.title)}</b>
          <span class="jk-meta">${esc(jikanMeta(it))}</span>
          ${it.synopsis ? `<span class="jk-syn">${esc(it.synopsis)}</span>` : ''}
        </span>
      </button>`).join('')}</div>`;
  $$('#jkBody [data-jk]').forEach((el) => {
    el.onclick = () => {
      const it = JIKAN.items[Number(el.dataset.jk)];
      if (it) jikanOpen(it);
    };
  });
}

function jikanOpen(it) {
  const facts = [];
  if (it.score) facts.push('score ' + it.score.toFixed(2));
  if (it.rank) facts.push('rank #' + it.rank);
  if (it.eps) facts.push(it.eps + ' episodes');
  if (it.chaps) facts.push(it.chaps + ' chapters');
  if (it.year) facts.push(String(it.year));
  if (it.kind) facts.push(it.kind);
  if (it.favorites) facts.push(fmt(it.favorites) + ' favourites');
  if (it.members) facts.push(fmt(it.members) + ' members');
  if (it.status) facts.push(it.status);
  openModal({
    title: it.title,
    wide: true,
    body: `<div class="jk-detail">
      ${it.img ? `<img src="${esc(it.img)}" alt="">` : '<span></span>'}
      <div>
        <p class="jk-meta">${esc(facts.join(' · '))}</p>
        ${it.genres.length ? `<p class="jk-meta">${esc(it.genres.join(' · '))}</p>` : ''}
        <p class="jk-syn">${esc(it.synopsis || 'no synopsis on file.')}</p>
      </div>
    </div>`,
    footer: `<a class="btn sm" href="${esc(it.url)}" target="_blank" rel="noopener noreferrer">Open on MyAnimeList</a>
      <button class="btn sm ghost" data-close>Close</button>`
  });
}

/* ================= games ================= */
const stashArt = (st, cls) => {
  const mono = `<b>${esc(String(st.id).slice(0, 3).toUpperCase())}</b>`;
  return st.art
    ? `<span class="${cls} sc-art-plate">${mono}<img loading="lazy" src="${esc(st.art)}" alt=""${altAttr(st.artAlt || coverAlts(st.art))}></span>`
    : `<span class="${cls} sc-art-plate">${mono}<img loading="lazy" class="is-poster" src="${esc(pixelPoster(st.id, posterMark(st.name)))}" alt=""></span>`;
};

function stashCard(st, i) {
  return `
    <button class="stash-card" data-stash="${esc(st.id)}">
      ${stashArt(st, 'sc-art')}
      <span class="sc-index">${String((i || 0) + 1).padStart(2, '0')}</span>
      <div>
        <div class="sc-name">${esc(st.name)}</div>
        <div class="sc-tag">${esc(st.tag || 'stash')}</div>
      </div>
      <p class="sc-desc-inline">${esc(st.desc || '')}</p>
      <div class="sc-count"><b>${stashCount(st)}</b> ${gamesWord(stashCount(st))}</div>
      <div class="sc-arrow">&#8594;</div>
      <div class="sc-info">
        <h4>${esc(st.name)}</h4>
        <p>${esc(st.desc || 'No description yet.')}</p>
        <div class="sc-info-count">${stashCount(st)} ${gamesWord(stashCount(st))} &middot; click to open the stash</div>
      </div>
    </button>`;
}
function soonCard(st) {
  return `
    <div class="stash-card soon">
      <span class="badge-soon">soon</span>
      <div>
        <div class="sc-name">${esc(st.name)}</div>
        <div class="sc-tag">not wired yet</div>
      </div>
      <p class="sc-soon-desc">${esc(st.desc)}</p>
      <div class="sc-count"><b>--</b> games &middot; future build</div>
    </div>`;
}
function renderGames() {
  $('#view').innerHTML = `
    <div class="page-head">
      <div>
        <div class="eyebrow">library</div>
        <h1 class="page-title">Game stashes</h1>
        <p class="page-sub">Hover a card for the stash description and its game count. Click to open the hidden library.</p>
      </div>
      <span class="chip">${CONFIG.stashes.length} live &middot; ${CONFIG.comingSoon.length} soon</span>
    </div>
    <div class="section-label">live now <span class="n">${CONFIG.stashes.length} stashes</span></div>
    <div class="stash-grid">${CONFIG.stashes.map(stashCard).join('')}</div>
    <div class="section-label">coming soon <span class="n">${CONFIG.comingSoon.length} stashes</span></div>
    <div class="stash-grid">${CONFIG.comingSoon.map(soonCard).join('')}</div>
    <footer class="legal"><span>fluxus</span><span>games run from their own cdn</span></footer>`;
  $$('#view [data-stash]').forEach((el) => {
    el.onclick = () => { goHash('#/stash/' + el.dataset.stash); };
  });
}

/* cover art may land as .png, .jpg or .webp, so every cover carries the rest of
   the list and the error handler walks it before giving up on the artwork */
function coverAlts(url) {
  const m = /\.(png|jpe?g|webp|gif|avif)$/i.exec(String(url || ''));
  if (!m) return [];
  const stem = url.slice(0, -m[0].length);
  const have = m[0].toLowerCase();
  return ['.png', '.jpg', '.jpeg', '.webp', '.gif'].filter((e) => e !== have).map((e) => stem + e);
}
const altAttr = (list) => (list && list.length ? ` data-alt="${esc(JSON.stringify(list))}"` : '');

/* ================= stash library ================= */
const PAGE = 60;
const lib = { stash: null, games: [], filtered: [], shown: 0, observer: null };
const stashMemo = { id: null, search: '', scroll: 0, restore: false };

function identicon(name) {
  let h = 2166136261;
  for (let i = 0; i < name.length; i++) { h ^= name.charCodeAt(i); h = Math.imul(h, 16777619) >>> 0; }
  let cells = '';
  for (let y = 0; y < 6; y++) {
    for (let x = 0; x < 3; x++) {
      if ((h >>> ((y * 3 + x) % 30)) & 1) {
        cells += "<rect x='" + x + "' y='" + y + "' width='1' height='1'/>" +
          "<rect x='" + (5 - x) + "' y='" + y + "' width='1' height='1'/>";
      }
    }
  }
  const svg = "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 6 6' shape-rendering='crispEdges'><g fill='%237d7d7d'>" + cells + '</g></svg>';
  return 'data:image/svg+xml,' + svg;
}
/* Some shelves ship no artwork (orion222222/games has no images/ folder), so a
   coverless entry gets a poster drawn from its own initials: a 3x5 pixel font on
   a dark plate, seeded so every game's grain differs. No external assets. */
const PIXEL_GLYPHS = {
  A: '111,101,111,101,101', B: '110,101,110,101,110', C: '111,100,100,100,111',
  D: '110,101,101,101,110', E: '111,100,111,100,111', F: '111,100,111,100,100',
  G: '111,100,101,101,111', H: '101,101,111,101,101', I: '111,010,010,010,111',
  J: '001,001,001,101,111', K: '101,101,110,101,101', L: '100,100,100,100,111',
  M: '101,111,111,101,101', N: '110,101,101,101,101', O: '111,101,101,101,111',
  P: '111,101,111,100,100', Q: '111,101,101,111,001', R: '111,101,110,101,101',
  S: '111,100,111,001,111', T: '111,010,010,010,010', U: '101,101,101,101,111',
  V: '101,101,101,101,010', W: '101,101,111,111,101', X: '101,101,010,101,101',
  Y: '101,101,010,010,010', Z: '111,001,010,100,111',
  0: '111,101,101,101,111', 1: '010,110,010,010,111', 2: '111,001,111,100,111',
  3: '111,001,111,001,111', 4: '101,101,111,001,001', 5: '111,100,111,001,111',
  6: '111,100,111,101,111', 7: '111,001,001,001,001', 8: '111,101,111,101,111',
  9: '111,101,111,001,111', '?': '111,001,010,000,010'
};

function pixelPoster(seed, mark) {
  const key = String(seed);
  let h = 2166136261;
  for (let i = 0; i < key.length; i++) { h ^= key.charCodeAt(i); h = Math.imul(h, 16777619) >>> 0; }
  const rnd = () => {
    h ^= h << 13; h >>>= 0; h ^= h >>> 17; h ^= h << 5; h >>>= 0;
    return h / 4294967296;
  };
  const W = 32, cells = [];
  const put = (x, y, w, hh, fill) =>
    cells.push("<rect x='" + x + "' y='" + y + "' width='" + w + "' height='" + hh + "' fill='" + fill + "'/>");

  // grain band across the top, thinning downward: reads as a dithered sky
  for (let y = 3; y < 9; y++) {
    for (let x = 3; x < W - 3; x++) {
      if (rnd() < 0.42 - (y - 3) * 0.06) put(x, y, 1, 1, (x + y) % 4 ? '#1c1c20' : '#34343b');
    }
  }
  // barcode rules anchor the bottom of the tile
  for (let i = 0; i < 5; i++) {
    const bw = 2 + Math.floor(rnd() * 5);
    put(4 + i * 5, 26 + (i % 2), bw, 1, i % 2 ? '#4a4a52' : '#6a6a73');
  }
  // frame
  put(1, 1, W - 2, 1, '#2a2a30');
  put(1, W - 2, W - 2, 1, '#2a2a30');
  put(1, 1, 1, W - 2, '#2a2a30');
  put(W - 2, 1, 1, W - 2, '#2a2a30');

  // initials in the 3x5 pixel face, centred between the sky and the barcode
  const letters = (String(mark || '?').toUpperCase().replace(/[^A-Z0-9?]/g, '') || '?').slice(0, 2).split('');
  const scale = 3;
  const glyphW = 3 * scale, gap = scale, totalW = letters.length * glyphW + (letters.length - 1) * gap;
  let x0 = Math.round((W - totalW) / 2), y0 = 9;
  letters.forEach((ch) => {
    const rows = (PIXEL_GLYPHS[ch] || PIXEL_GLYPHS['?']).split(',');
    rows.forEach((row, ry) => {
      for (let rx = 0; rx < 3; rx++) {
        if (row[rx] === '1') put(x0 + rx * scale, y0 + ry * scale, scale, scale, '#f2f2f2');
      }
    });
    x0 += glyphW + gap;
  });

  // explicit width/height: without an intrinsic size the browser assumes 300x150,
  // and object-fit:cover then zooms the poster and crops the initials
  const svg = "<svg xmlns='http://www.w3.org/2000/svg' width='" + W + "' height='" + W +
    "' viewBox='0 0 " + W + " " + W + "' shape-rendering='crispEdges'>" +
    "<rect width='" + W + "' height='" + W + "' fill='#0b0b0c'/>" + cells.join('') + '</svg>';
  return 'data:image/svg+xml,' + encodeURIComponent(svg);
}

/* two letters for the poster face: word initials, else the first two letters */
function posterMark(name) {
  const words = String(name).replace(/[^A-Za-z0-9 ]/g, ' ').trim().split(/\s+/).filter(Boolean);
  if (words.length > 1) return (words[0][0] + words[1][0]).toUpperCase();
  return (words[0] || '?').slice(0, 2).toUpperCase();
}

function monogram(name) {
  const words = String(name).replace(/[^a-z0-9 ]/gi, ' ').trim().split(/\s+/).filter(Boolean);
  const mark = words.slice(0, 2).map((w) => w[0]).join('') || String(name).slice(0, 2);
  return mark.toUpperCase();
}

// A link, not a button: ctrl/middle click and the context menu open a real tab.
function gameCardHTML(g) {
  return `
    <a class="game-card" data-gid="${esc(g.id)}"${g.download ? ' data-dl="1"' : ''} href="${esc(gameHref(lib.stash.id, g.id, 'detached=1'))}" title="${esc(g.name)}">
      <div class="thumb">
        <span class="g-mono" aria-hidden="true">${esc(monogram(g.name))}</span>
        <img loading="lazy"${g.cover ? '' : ' class="is-poster"'} src="${esc(g.cover || pixelPoster(g.id || g.name, posterMark(g.name)))}" alt=""${g.cover ? altAttr(g.coverAlt || coverAlts(g.cover)) : ''}>
        ${g.size ? `<span class="g-tag">${g.download ? '&darr; ' : ''}${esc(g.size)}</span>` : ''}
        <div class="g-play"><span>${g.download ? 'Get' : 'Play'}</span></div>
      </div>
      <div class="g-name">${esc(g.name)}</div>
    </a>`;
}
function skeletonGrid(n) {
  return `<div class="game-grid">${Array.from({ length: n }).map(() => '<div class="skeleton"></div>').join('')}</div>`;
}
function appendPage() {
  const grid = $('#gameGrid');
  if (!grid) return;
  const chunk = lib.filtered.slice(lib.shown, lib.shown + PAGE);
  grid.insertAdjacentHTML('beforeend', chunk.map(gameCardHTML).join(''));
  lib.shown += chunk.length;
  const counter = $('#gameCount');
  if (counter) counter.textContent = fmt(lib.filtered.length) + ' ' + gamesWord(lib.filtered.length);
  const more = $('#loadMore');
  if (more) more.classList.toggle('hide', lib.shown >= lib.filtered.length);
}
function applyFilter(q) {
  const needle = q.trim().toLowerCase();
  lib.filtered = needle ? lib.games.filter((g) => g.name.toLowerCase().includes(needle)) : lib.games.slice();
  lib.shown = 0;
  const area = $('#gameArea');
  if (!area) return;
  if (!lib.filtered.length) {
    area.innerHTML = `<div class="empty">NO GAMES MATCH "${esc(q)}"<br><br>Try a shorter search.</div>`;
    const counter = $('#gameCount');
    if (counter) counter.textContent = '0 games';
    return;
  }
  area.innerHTML = `<div class="game-grid" id="gameGrid"></div>
    <div class="load-more" id="loadMore"><button class="btn" data-more>Load more</button></div>
    <div class="sentinel" id="sentinel"></div>`;
  appendPage();
  const more = $('#loadMore [data-more]');
  if (more) more.onclick = appendPage;
  if (lib.observer) lib.observer.disconnect();
  lib.observer = new IntersectionObserver((entries) => {
    if (entries.some((e) => e.isIntersecting)) appendPage();
  }, { rootMargin: '600px' });
  const sentinel = $('#sentinel');
  if (sentinel) lib.observer.observe(sentinel);
}
async function renderStash(id) {
  const stash = findStash(id);
  const view = $('#view');
  if (!stash) {
    view.innerHTML = `<div class="empty">UNKNOWN STASH<br><br><a class="btn sm" href="#/games">Back to games</a></div>`;
    return;
  }
  lib.stash = stash; lib.games = []; lib.filtered = []; lib.shown = 0;
  if (lib.observer) { lib.observer.disconnect(); lib.observer = null; }
  view.innerHTML = `
    <div class="stash-head">
      <button class="icon-btn" data-back aria-label="Back to games">${icon('back')}</button>
      <div style="min-width:0">
        <div class="eyebrow">${esc(stash.tag || 'stash')}</div>
        <h1 class="page-title" style="font-size:clamp(13px,2vw,20px)">${esc(stash.name)}</h1>
      </div>
      <div class="search-wrap">${icon('search')}<input id="gameSearch" type="search" placeholder="Search ${esc(stash.name)}…" autocomplete="off" spellcheck="false"></div>
      <span class="chip" id="gameCount">loading…</span>
    </div>
    <div id="gameArea">${skeletonGrid(12)}</div>
    ${stash.id === 'scratch' ? `<div class="panel" style="margin-top:18px"><h3>ProjectScratch ids</h3><p class="hint">Drop more project ids into <b>CONFIG.stashes &rarr; scratch.ids</b> — each entry takes <b>{ id, name }</b>.</p></div>` : ''}
    <footer class="legal"><span>${esc(stash.name)}</span><span>served from cdn</span></footer>`;
  $('[data-back]', view).onclick = () => { goHash('#/games'); };
  const memo = stashMemo.id === stash.id ? stashMemo : null;
  const input = $('#gameSearch');
  if (memo && memo.search) input.value = memo.search;
  let debounce;
  input.oninput = () => {
    stashMemo.id = stash.id;
    stashMemo.search = input.value;
    clearTimeout(debounce);
    debounce = setTimeout(() => applyFilter(input.value), 120);
  };
  $('#gameArea').addEventListener('click', (e) => {
    const card = e.target.closest('[data-gid]');
    if (!card) return;
    // ctrl / cmd / shift / middle click belongs to the browser: let it open the href
    if (e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;
    e.preventDefault();
    stashMemo.id = stash.id;
    stashMemo.search = input.value;
    stashMemo.scroll = window.scrollY;
    stashMemo.restore = true;
    openGame(stash, card.dataset.gid);
  });
  try {
    lib.games = await getStashGames(stash);
    if (!lib.stash || lib.stash.id !== stash.id) return;
    lib.filtered = lib.games.slice();
    applyFilter(memo ? memo.search : '');
    if (memo && memo.restore) {
      memo.restore = false;
      requestAnimationFrame(() => window.scrollTo(0, memo.scroll));
    }
  } catch (err) {
    $('#gameArea').innerHTML = `
      <div class="empty">
        CDN DID NOT ANSWER<br><br>
        ${esc(err.message || 'network error')}<br><br>
        <button class="btn sm" data-retry>Retry</button>
        <a class="btn sm" href="${esc((stash.zones || [stash.manifest || '#'])[0] || '#')}" target="_blank" rel="noopener">Open source</a>
      </div>`;
    const retry = $('[data-retry]', $('#gameArea'));
    if (retry) retry.onclick = () => { STASH_MEM.delete(stash.id); store.del(CACHE_TAG + stash.id); renderStash(stash.id); };
    const counter = $('#gameCount');
    if (counter) counter.textContent = 'offline';
  }
}

/* ================= browser ================= */
function renderBrowserPage() {
  $('#view').innerHTML = `
    <div class="page-head">
      <div>
        <div class="eyebrow">proxy</div>
        <h1 class="page-title">Browser</h1>
        <p class="page-sub">URLs stay hidden here. Pick a browser and it opens fullscreen with its own collapsible rail.</p>
      </div>
      <span class="chip">${allBrowsers().length} browsers</span>
    </div>
    <div class="browser-grid">
      ${allBrowsers().map((b) => `
        <div class="browser-card" data-browse="${esc(b.id)}" role="button" tabindex="0">
          <div class="b-head">
            <div class="b-name">${esc(b.name)}</div>
            ${b.custom ? '<span class="b-tag">yours</span>' : ''}
          </div>
          <div class="b-desc">${esc(b.desc || (b.custom ? b.urls[0] : ''))}</div>
          <div class="b-launch">${icon('globe')} Launch browser &#8594;</div>
          ${b.custom ? `<div class="b-tools">
            <button data-edit-browser="${esc(b.id)}">Rename</button>
            <button class="b-danger" data-del-browser="${esc(b.id)}">Remove</button>
          </div>` : ''}
        </div>`).join('')}
      <button class="browser-card add-card" data-add-browser>
        <div class="plus">+</div>
        <div class="b-name">Add your own</div>
        <div class="b-desc">Name a proxy link and it is saved here for next time.</div>
        <div class="b-launch">${icon('globe')} Add browser &#8594;</div>
      </button>
    </div>
    <div class="panel" style="margin-top:22px">
      <h3>How it works</h3>
      <p class="hint">The address bar is gone on purpose. Inside the browser, the left rail lets you change browser, go back or pop the page into an about:blank tab.</p>
      <div class="row"><div class="r-label">Default browser<small>Change it here or from the in-session rail.</small></div>
        <div class="tabs" style="margin:0">${allBrowsers().map((b) => `<button class="tab" data-default-browser="${esc(b.id)}" aria-selected="${SETTINGS.browser === b.id}">${esc(b.name)}</button>`).join('')}</div>
      </div>
    </div>
    <footer class="legal"><span>hidden urls</span><span>about:blank supported</span></footer>`;
  $$('#view [data-browse]').forEach((el) => {
    const open = () => goHash('#/browse/' + el.dataset.browse);
    el.onclick = open;
    el.onkeydown = (e) => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); open(); } };
  });
  const add = $('#view [data-add-browser]');
  if (add) add.onclick = () => openBrowserEditor(null, (id) => { renderBrowserPage(); toast('LAUNCH IT FROM ITS CARD'); });
  $$('#view [data-edit-browser]').forEach((el) => {
    el.onclick = (e) => { e.stopPropagation(); openBrowserEditor(el.dataset.editBrowser); };
  });
  $$('#view [data-del-browser]').forEach((el) => {
    el.onclick = (e) => { e.stopPropagation(); confirmRemoveBrowser(el.dataset.delBrowser); };
  });
  $$('#view [data-default-browser]').forEach((el) => {
    el.onclick = () => {
      SETTINGS.browser = el.dataset.defaultBrowser;
      saveSettings();
      $$('#view [data-default-browser]').forEach((b) => b.setAttribute('aria-selected', String(b.dataset.defaultBrowser === SETTINGS.browser)));
      toast('DEFAULT BROWSER SET: ' + el.textContent);
    };
  });
}

/* ================= youtube ================= */
/* The tab hosts the Fluxus watch client, which is the front half of a two-part
   app: search, streams and sign-in all answer at /api on a TypeType server. A
   static host cannot answer those, so embeds is what the tab opens by default
   and what a build without a server drops back to.

   The build used to be pulled from the cdn and injected as srcdoc. A srcdoc
   document has no address, so the client's router parsed about:srcdoc as its
   location: relative links threw "Invalid base URL", and the watch page
   rendered its player as the floating mini player instead of the page player,
   because nothing looked like /watch to it. Framing the same file over http
   from the server keeps the router honest, so the build is now loaded by url
   with its api pinned to the host that serves it. */
const TT_PIPED = [
  'https://api.piped.private.coffee',
  'https://pipedapi.adminforge.de',
  'https://pipedapi.kavin.rocks'
];
const TT_PIPED_TIMEOUT = 4000;
const TT = { busy: false, error: '', results: [], query: '', video: null };

const ttSource = () => {
  const raw = store.get('tt.src', '');
  return /^https?:\/\//i.test(String(raw || '')) ? String(raw) : '';
};
const TT_MODES = ['embeds', 'server', 'build'];
const ttMode = () => {
  const mode = store.get('tt.mode', 'embeds');
  return TT_MODES.includes(mode) ? mode : 'embeds';
};
const ttSetMode = (mode) => store.set('tt.mode', mode);
const ttHost = (url) => { try { return new URL(url).host; } catch (e) { return 'source'; } };

function ttNote(text) {
  const el = $('#ttNote');
  if (el) el.textContent = text;
}

function ttFrame() {
  const shell = $('#ttShell');
  if (!shell) return null;
  const old = $('#ttFrame');
  if (old) old.remove();
  const frame = document.createElement('iframe');
  frame.id = 'ttFrame';
  frame.title = 'YouTube';
  frame.setAttribute('allow', 'autoplay; fullscreen; encrypted-media; picture-in-picture; clipboard-write; camera; microphone');
  frame.referrerPolicy = 'no-referrer';
  shell.appendChild(frame);
  const load = $('#ttLoad');
  if (load) load.remove();
  return frame;
}

function ttApi() {
  const src = ttSource();
  return src ? src.replace(/\/+$/, '') + '/api' : '';
}

/* The client resolves /api on its own origin, which is the server that served
   it. The query pins that anyway, so an instance behind a path prefix still
   points at itself, and the patched build honours it. */
function ttBuildUrl() {
  const src = ttSource();
  if (!src) return '';
  try {
    const url = new URL(src);
    url.searchParams.set('api', ttApi());
    return url.href;
  } catch (err) {
    return src;
  }
}

function ttMountBuild() {
  const url = ttBuildUrl();
  if (!url) return;
  const frame = ttFrame();
  if (!frame) return;
  frame.onload = () => ttNote(ttHost(url) + ' · build');
  frame.src = url;
  ttNote(ttHost(url) + ' · build');
}

/* Cheap liveness check before framing: /api/instance answers json and carries
   CORS, so a dead or api-less source is caught here instead of behind an
   opaque error page. */
async function ttApiAlive(api) {
  try {
    const res = await fetch(api + '/instance', { cache: 'no-store' });
    return res.ok;
  } catch (err) {
    return false;
  }
}

function ttMountSource() {
  const src = ttSource();
  if (!src) return;
  const frame = ttFrame();
  if (!frame) return;
  frame.onload = () => ttNote(ttHost(src) + ' · loaded');
  frame.src = src;
  ttNote(ttHost(src) + ' · connecting');
}

function ttNeedServer() {
  const shell = $('#ttShell');
  if (!shell) return;
  const server = ttSource();
  const body = server
    ? 'A server is set, but its /api did not answer from this browser. Either the address is down, or it is not a TypeType server, or it refuses cross-origin calls. Open it on its own to see which.'
    : 'The build is only the front half. Search, streams and sign-in answer at /api on a TypeType server, so a static host has nothing to reply with. Run the stack once (docker compose), paste its address in Source, and this tab frames it.';
  shell.innerHTML = fallbackPanel('TypeType needs its server', body,
    `${server ? '<button class="btn primary" data-tt-server>Open the server</button>' : '<button class="btn primary" data-tt-source>Paste a server</button>'}
     <button class="btn" data-tt-embeds>Use embeds</button>
     <a class="btn" href="https://watch.typetype.video" target="_blank" rel="noopener">Public instance</a>`);
  const pick = $('[data-tt-source]', shell);
  if (pick) pick.onclick = () => ttSourceModal();
  const open = $('[data-tt-server]', shell);
  if (open) open.onclick = () => { ttSetMode('server'); renderYouTube(true); };
  const embeds = $('[data-tt-embeds]', shell);
  if (embeds) embeds.onclick = () => { ttSetMode('embeds'); renderYouTube(true); };
  ttNote(server ? 'api down' : 'no server');
}

async function ttFetch() {
  if (ttMode() === 'server') { ttMountSource(); return; }
  if (TT.busy) return;
  TT.busy = true;
  ttNote('checking the source…');
  const alive = await ttApiAlive(ttApi());
  TT.busy = false;
  if (!document.body.contains($('#ttShell'))) return;
  if (!alive) { ttNeedServer(); return; }
  ttMountBuild();
}

function ttSourceModal() {
  const current = ttSource();
  openModal({
    title: 'YouTube source',
    body: `
      <p class="hint">TypeType is two parts: the page and the server behind /api. Paste the address of a server you run and this tab frames it as it is, sign-in and streams included. An empty field returns to the embed player, which needs no server.</p>
      <label class="edit-label" for="tt-src">Server address</label>
      <input id="tt-src" type="url" autocomplete="off" placeholder="https://watch.example.com" value="${esc(current)}">
      <p class="hint">Build keeps the Fluxus-skinned single file and points it at the same address, which needs that server to allow this page in its ALLOWED_ORIGINS. A host that sends X-Frame-Options refuses both, so use New tab there. The stack is one docker compose: <a href="https://typetype-video.github.io/Docs-TypeType/self-hosting/quick-start" target="_blank" rel="noopener">self-hosting guide</a>.</p>`,
    footer: `<a class="btn" href="https://watch.typetype.video" target="_blank" rel="noopener">Public instance</a>
             <button class="btn" data-tt-reset>Use the embed player</button>
             <button class="btn primary" data-tt-save>Save</button>`,
    onMount: (wrap) => {
      const input = $('#tt-src', wrap);
      const save = (value) => {
        if (value) store.set('tt.src', value); else store.del('tt.src');
        ttSetMode(value ? 'server' : 'embeds');
        closeModal();
        renderYouTube(true);
        toast(value ? 'SOURCE SET: ' + ttHost(value).toUpperCase() : 'EMBED PLAYER RESTORED');
      };
      input.focus();
      input.onkeydown = (e) => { if (e.key === 'Enter') { e.preventDefault(); save(input.value.trim()); } };
      $('[data-tt-save]', wrap).onclick = () => {
        const value = input.value.trim();
        if (value && !/^https?:\/\//i.test(value)) { toast('USE AN HTTP OR HTTPS LINK', 'err'); return; }
        save(value);
      };
      $('[data-tt-reset]', wrap).onclick = () => save('');
    }
  });
}

/* ---- embed fallback ---- */
const ttClock = (secs) => {
  const n = Number(secs);
  if (!Number.isFinite(n) || n <= 0) return '';
  const h = Math.floor(n / 3600);
  const m = Math.floor((n % 3600) / 60);
  const s = Math.floor(n % 60);
  return (h ? h + ':' + String(m).padStart(2, '0') : String(m)) + ':' + String(s).padStart(2, '0');
};
const ttVideoId = (raw) => {
  const t = String(raw || '').trim();
  if (/^[a-zA-Z0-9_-]{11}$/.test(t)) return t;
  const m = t.match(/(?:v=|youtu\.be\/|\/shorts\/|\/embed\/|\/live\/)([a-zA-Z0-9_-]{11})/);
  return m ? m[1] : '';
};
const ttViews = (n) => {
  const v = Number(n);
  if (!Number.isFinite(v) || v <= 0) return '';
  if (v >= 1e9) return (v / 1e9).toFixed(1).replace(/\.0$/, '') + 'b views';
  if (v >= 1e6) return (v / 1e6).toFixed(1).replace(/\.0$/, '') + 'm views';
  if (v >= 1e3) return (v / 1e3).toFixed(1).replace(/\.0$/, '') + 'k views';
  return v + ' views';
};

const ttPipedCache = new Map();

const ttPipedGet = (host, path) =>
  fetch(host + path, { signal: AbortSignal.timeout ? AbortSignal.timeout(TT_PIPED_TIMEOUT) : undefined })
    .then((res) => {
      if (!res.ok) throw new Error(host + ' answered ' + res.status);
      return res.json();
    });

async function ttPiped(path) {
  if (ttPipedCache.has(path)) return ttPipedCache.get(path);
  // Mirrors die often. Try the one that answered last, then race the rest so a
  // dead host costs one round trip instead of a full timeout.
  const known = store.get('tt.mirror', '');
  if (known && TT_PIPED.includes(known)) {
    try {
      const data = await ttPipedGet(known, path);
      ttPipedCache.set(path, data);
      return data;
    } catch (err) { /* fall through to the others */ }
  }
  const rest = TT_PIPED.filter((h) => h !== known);
  const data = await Promise.any(rest.map((host) =>
    ttPipedGet(host, path).then((d) => { store.set('tt.mirror', host); return d; })));
  ttPipedCache.set(path, data);
  return data;
}

async function ttSearch(term) {
  const direct = ttVideoId(term);
  if (direct) { ttPlay(direct, ''); return; }
  TT.query = term;
  ttNote('searching…');
  try {
    const data = await ttPiped('/search?q=' + encodeURIComponent(term) + '&filter=videos');
    TT.results = (Array.isArray(data.items) ? data.items : [])
      .filter((it) => it && it.type === 'stream')
      .map((it) => ({
        id: ttVideoId(it.url),
        title: it.title || 'untitled',
        channel: it.uploaderName || '',
        thumb: it.thumbnail || '',
        dur: ttClock(it.duration),
        views: ttViews(it.views)
      }))
      .filter((it) => it.id);
    ttNote(TT.results.length + ' results');
    ttPaintResults();
  } catch (err) {
    ttNote('search is down');
    const grid = $('#ttResults');
    if (grid) {
      grid.innerHTML = fallbackPanel('the mirrors did not answer',
        'Search runs on public piped instances, so it stops when they do. Paste a youtube link in the box above and it plays anyway.',
        '<button class="btn" data-tt-retry-search>Try again</button>');
      const retry = $('[data-tt-retry-search]', grid);
      if (retry) retry.onclick = () => ttSearch(term);
    }
  }
}

function ttPaintResults() {
  const grid = $('#ttResults');
  if (!grid) return;
  if (!TT.results.length) {
    grid.innerHTML = fallbackPanel('nothing came back', 'Try another word, or paste a link to a video.', '');
    return;
  }
  grid.innerHTML = TT.results.map((v) => `
    <button class="tt-card" data-tt-video="${esc(v.id)}" data-tt-title="${esc(v.title)}">
      <img src="${esc(v.thumb)}" alt="" loading="lazy" referrerpolicy="no-referrer">
      <b>${esc(v.title)}</b>
      <small>${esc([v.channel, v.views, v.dur].filter(Boolean).join(' · '))}</small>
    </button>`).join('');
  $$('#ttResults [data-tt-video]').forEach((el) => {
    el.onclick = () => ttPlay(el.dataset.ttVideo, el.dataset.ttTitle);
  });
}

function ttPlay(id, title) {
  const shell = $('#ttShell');
  if (!shell || !id) return;
  TT.video = { id, title: title || '' };
  ttNote('watching');
  shell.innerHTML = `
    <div class="tt-play">
      <iframe src="https://www.youtube.com/embed/${esc(id)}?autoplay=1&rel=0&modestbranding=1"
        title="${esc(title || 'YouTube video')}"
        allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; fullscreen"
        referrerpolicy="strict-origin-when-cross-origin" allowfullscreen></iframe>
      <div class="tt-play-bar">
        <b>${esc(title || id)}</b>
        <div class="tt-acts">
          <button class="tt-btn" data-tt-backresults>${icon('back')} Results</button>
          <a class="tt-btn" href="https://www.youtube.com/watch?v=${esc(id)}" target="_blank" rel="noopener">${icon('ext')} YouTube</a>
        </div>
      </div>
    </div>`;
  const back = $('[data-tt-backresults]', shell);
  if (back) back.onclick = () => {
    TT.video = null;
    ttRenderEmbeds();
    ttPaintResults();
    ttNote(TT.results.length ? TT.results.length + ' results' : 'embeds');
  };
}

function ttRenderEmbeds() {
  const shell = $('#ttShell');
  if (!shell) return;
  shell.innerHTML = `
    <div class="tt-embeds">
      <form class="search-form" id="ttForm">
        ${icon('search')}
        <input id="ttQuery" type="search" autocomplete="off" placeholder="Search youtube, or paste a link" value="${esc(TT.query)}" aria-label="Search">
      </form>
      <div class="tt-results" id="ttResults"></div>
      <div class="tt-hintline">search runs on public piped mirrors · playback is youtube's own embed</div>
    </div>`;
  const form = $('#ttForm', shell);
  const input = $('#ttQuery', shell);
  form.onsubmit = (e) => {
    e.preventDefault();
    const term = input.value.trim();
    if (!term) return;
    ttSearch(term);
  };
  if (TT.video) { ttPlay(TT.video.id, TT.video.title); return; }
  if (TT.results.length) ttPaintResults();
  else {
    const grid = $('#ttResults', shell);
    grid.innerHTML = fallbackPanel('paste a link or search',
      'Type a video name, or drop a youtube link in the box and it opens straight away.', '');
    ttNote('embeds');
  }
}

function renderYouTube(force) {
  // A live frame is left alone so a re-render does not restart the app.
  if (!force && $('#ttFrame')) return;
  const mode = ttMode();
  const src = ttSource();
  const sub = mode === 'embeds' ? 'embed player' : (mode === 'server' ? 'own host' : 'pinned build');
  const note = mode === 'embeds'
    ? 'embeds'
    : (mode === 'server' ? esc(ttHost(src)) : (ttApi() ? esc(ttHost(src) + ' api') : 'no server'));
  const bootText = mode === 'embeds'
    ? ['opening the player', 'search, then press play']
    : (mode === 'server'
      ? ['opening the source', esc(ttHost(src))]
      : (ttApi() ? ['opening the build', 'the source serves the client with its api pinned'] : ['checking the source', 'the build needs a TypeType server']));
  $('#view').innerHTML = `
    <div class="tt-page">
      <div class="tt-bar">
        <span class="tt-dot"></span>
        <b>YouTube</b>
        <span class="tt-sub">${sub}</span>
        <span class="tt-note" id="ttNote">${note}</span>
        <div class="tt-acts">
          <button class="tt-btn" data-tt-source>${icon('globe')} Source</button>
          ${mode !== 'build' ? `<button class="tt-btn" data-tt-build>${icon('play')} Build</button>` : ''}
          ${mode !== 'embeds' ? `<button class="tt-btn" data-tt-embeds>${icon('play')} Embeds</button>` : ''}
          <button class="tt-btn" data-tt-reload>${icon('reload')} Reload</button>
          <button class="tt-btn" data-tt-newtab>${icon('ext')} New tab</button>
        </div>
      </div>
      <div class="tt-shell" id="ttShell">
        <div class="tt-load" id="ttLoad">
          <span class="tt-spin"></span>
          <b>${bootText[0]}</b>
          <small>${bootText[1]}</small>
        </div>
      </div>
    </div>`;
  const source = $('#view [data-tt-source]');
  if (source) source.onclick = () => ttSourceModal();
  const toBuild = $('#view [data-tt-build]');
  if (toBuild) toBuild.onclick = () => { ttSetMode('build'); renderYouTube(true); };
  const toEmbeds = $('#view [data-tt-embeds]');
  if (toEmbeds) toEmbeds.onclick = () => { ttSetMode('embeds'); renderYouTube(true); };
  const reload = $('#view [data-tt-reload]');
  if (reload) reload.onclick = () => {
    if (mode === 'embeds') {
      TT.video = null;
      ttRenderEmbeds();
      if (TT.query) ttSearch(TT.query); else ttNote('embeds');
      return;
    }
    if (mode === 'server') { ttMountSource(); toast('SOURCE RELOADED'); return; }
    ttMountBuild();
    toast('BUILD RELOADED');
  };
  const newTab = $('#view [data-tt-newtab]');
  if (newTab) newTab.onclick = () => {
    if (mode === 'embeds') {
      const url = TT.video ? 'https://www.youtube.com/watch?v=' + TT.video.id : 'https://www.youtube.com';
      if (!window.open(url, '_blank')) toast('POPUP BLOCKED', 'err');
      return;
    }
    const target = mode === 'build' && ttApi() ? ttBuildUrl() : src;
    if (!target) { toast('SET A SOURCE FIRST', 'err'); return; }
    if (!window.open(target, '_blank')) toast('POPUP BLOCKED', 'err');
  };
  if (mode === 'embeds') { ttRenderEmbeds(); return; }
  if (mode === 'server') { ttMountSource(); return; }
  if (!ttApi()) { ttNeedServer(); return; }
  ttFetch();
}

/* ================= settings ================= */
const THEMES = [
  { id: 'midnight', name: 'Midnight', colors: ['#000', '#fff'] },
  { id: 'paper', name: 'Paper', colors: ['#fff', '#000'] },
  { id: 'graphite', name: 'Graphite', colors: ['#141414', '#e9e9e9'] },
  { id: 'void', name: 'Void', colors: ['#000', '#fff'] },
  { id: 'dusk', name: 'Dusk', colors: ['#0b0b0b', '#cfcfcf'] },
  { id: 'ink', name: 'Ink', colors: ['#060a11', '#e6edf7'] },
  { id: 'sepia', name: 'Sepia', colors: ['#f3ebdd', '#2b2118'] },
  { id: 'xmas', name: 'Xmas', colors: ['#03060e', '#eef6ff'] }
];

/* Google Forms only embeds when the URL carries embedded=true, so a plain
   share link pasted in Settings is rewritten instead of rejected. */
function formEmbedUrl(raw) {
  const url = String(raw || '').trim();
  if (!/^https?:\/\/docs\.google\.com\/forms\//.test(url)) return url;
  if (/[?&]embedded=true/.test(url)) return url;
  const [base, query = ''] = url.split('?');
  const keep = query.split('&').filter((p) => p && !/^(usp|fbzx|hl|pli)=/.test(p));
  keep.push('embedded=true');
  return base + '?' + keep.join('&');
}

function formShareUrl(url) {
  const u = String(url || '');
  if (!/[?&]embedded=true/.test(u)) return u;
  const [base, query = ''] = u.split('?');
  const keep = query.split('&').filter((p) => p && p !== 'embedded=true');
  return keep.length ? base + '?' + keep.join('&') : base;
}

function formPanel(kind, title, hint) {
  const url = SETTINGS.forms[kind] || '';
  return `
    <div class="panel">
      <h3>${esc(title)}</h3>
      <p class="hint">${esc(hint)}</p>
      ${url
        ? `<iframe class="form-embed" src="${esc(url)}" title="${esc(title)}" loading="lazy">Loading form…</iframe>
           <div class="row">
             <div class="r-label">Linked form<small>${esc(url)}</small></div>
             <div class="form-acts">
               <a class="btn sm" href="${esc(formShareUrl(url))}" target="_blank" rel="noopener noreferrer">Open in a new tab</a>
               <button class="btn sm ghost" data-unlink-form="${kind}">Unlink</button>
             </div>
           </div>
           <p class="settings-note">Forms that ask for a Google sign-in cannot render inside a frame — the button above opens the same form in a tab where it always works.</p>`
        : `<div class="empty">NO FORM LINKED YET<br><br>Paste the Google Form link below and it sticks.</div>
           <div class="search-wrap" style="margin-top:14px;max-width:none">
             ${icon('doc')}
             <input id="formInput-${kind}" type="url" placeholder="https://docs.google.com/forms/d/e/…/viewform">
             <button class="btn sm" data-link-form="${kind}">Link</button>
           </div>`}
    </div>`;
}

function settingsHTML(tab) {
  const tabs = [['appearance', 'Appearance'], ['general', 'General'], ['privacy', 'Privacy'], ['suggestions', 'Suggestions'], ['help', 'Need help?']];
  let body = '';
  if (tab === 'appearance') {
    body = `
      <div class="panel">
        <h3>Themes</h3>
        <p class="hint">Eight skins, one palette at a time. December picks Xmas for you; pick any other and your choice sticks.</p>
        <div class="theme-grid">
          ${THEMES.map((t) => `
            <button class="theme-opt" data-theme-opt="${t.id}" aria-pressed="${SETTINGS.theme === t.id}">
              <span class="swatch"><span style="background:${t.colors[0]}"></span><span style="background:${t.colors[1]}"></span></span>
              ${esc(t.name)}
            </button>`).join('')}
        </div>
      </div>
      <div class="panel">
        <h3>Shape</h3>
        <p class="hint">Corners, spacing and the furniture around the pages.</p>
        <div class="row">
          <div class="r-label">Corners<small>Square pixel blocks or soft pills.</small></div>
          <div class="tabs" style="margin:0">
            ${[['sharp', 'Sharp'], ['soft', 'Soft'], ['round', 'Round']].map(([id, name]) => `<button class="tab" data-radius-opt="${id}" aria-selected="${SETTINGS.radius === id}">${name}</button>`).join('')}
          </div>
        </div>
        <div class="row">
          <div class="r-label">Density<small>Compact pulls the page closer together.</small></div>
          <div class="tabs" style="margin:0">
            ${[['comfy', 'Comfortable'], ['compact', 'Compact']].map(([id, name]) => `<button class="tab" data-density-opt="${id}" aria-selected="${SETTINGS.density === id}">${name}</button>`).join('')}
          </div>
        </div>
        <div class="row">
          <div class="r-label">Taskbar labels<small>Icons only when this is off.</small></div>
          <button class="switch" role="switch" data-toggle="docklabels" aria-checked="${SETTINGS.docklabels === 'on'}" aria-label="Taskbar labels"><i></i></button>
        </div>
        <div class="row">
          <div class="r-label">Title glow<small>The halo behind the wordmark and page titles.</small></div>
          <button class="switch" role="switch" data-toggle="glow" aria-checked="${SETTINGS.glow === 'on'}" aria-label="Title glow"><i></i></button>
        </div>
      </div>
      <div class="panel">
        <h3>Layout</h3>
        <p class="hint">Where the taskbar lives, and which pair of typefaces carries the pages.</p>
        <div class="row">
          <div class="r-label">Taskbar<small>Left is a transparent rail. Bottom is the classic floating dock.</small></div>
          <div class="tabs" style="margin:0">
            ${[['left', 'Left rail'], ['bottom', 'Bottom']].map(([id, name]) => `<button class="tab" data-nav-opt="${id}" aria-selected="${(SETTINGS.navpos || 'left') === id}">${name}</button>`).join('')}
          </div>
        </div>
        <div class="row">
          <div class="r-label">Type pairing<small>Display face on top, Inter underneath. Every page follows.</small></div>
          <div class="tabs" style="margin:0">
            ${TYPEPAIRS.map((t) => `<button class="tab" data-type-opt="${t.id}" aria-selected="${(SETTINGS.typepair || 'arcade') === t.id}" title="${esc(t.note)}">${esc(t.name)}</button>`).join('')}
          </div>
        </div>
      </div>
      <div class="panel">
        <h3>Colors</h3>
        <p class="hint">A tint for the active pill, switches, tabs and the title glow. Mono keeps it pure black and white.</p>
        <div class="opt-grid">
          ${ACCENTS.map((a) => `
            <button class="opt" data-accent="${a.id}" aria-pressed="${SETTINGS.accent === a.id}">
              <span class="dot" style="background:${a.color || 'var(--ink)'}"></span>${esc(a.name)}
            </button>`).join('')}
          <button class="opt" data-accent="custom" aria-pressed="${SETTINGS.accent === 'custom'}">
            <span class="dot" style="background:${esc(SETTINGS.accentCustom)}"></span>Custom
          </button>
        </div>
        <div class="row">
          <div class="r-label">Pick a custom tint<small>Used when Custom is selected.</small></div>
          <input class="color-input" type="color" id="accentPick" value="${esc(SETTINGS.accentCustom)}" aria-label="Custom accent color">
        </div>
      </div>
      <div class="panel">
        <h3>Custom background</h3>
        <p class="hint">Pick what sits behind every page.</p>
        <div class="opt-grid">
          ${BG_MODES.map((m) => `<button class="opt" data-bgmode="${m.id}" aria-pressed="${SETTINGS.bg === m.id}">${esc(m.name)}</button>`).join('')}
        </div>
        <div class="bg-preview" id="bgPreview" style="${SETTINGS.bgImage ? `background-image:url('${esc(SETTINGS.bgImage)}')` : ''}">${SETTINGS.bgImage ? '' : 'no custom image'}</div>
        <div class="field-row">
          <div class="search-wrap">
            ${icon('globe')}
            <input id="bgUrl" type="url" placeholder="https://example.com/background.jpg" value="${esc(String(SETTINGS.bgImage || '').startsWith('data:') ? '' : SETTINGS.bgImage || '')}">
            <button class="btn sm" data-bgurl>Use image</button>
          </div>
          <label class="btn sm ghost file-btn">Upload file<input type="file" id="bgFile" accept="image/*"></label>
          <button class="btn sm ghost" data-bgclear>${icon('trash')} Clear</button>
        </div>
        <div class="row" style="margin-top:14px">
          <div class="r-label">Backdrop dim<small>How far the wallpaper or art wall is faded behind the UI.</small></div>
          <div class="tabs" style="margin:0">
            ${[35, 55, 75, 90].map((d) => `<button class="tab" data-bgdim="${d}" aria-selected="${Number(SETTINGS.bgDim) === d}">${d}%</button>`).join('')}
          </div>
        </div>
      </div>
      <div class="panel">
        <h3>Motion</h3>
        <div class="row">
          <div class="r-label">Drifting title<small>The home title slides side to side and up and down at the same time.</small></div>
          <button class="switch" role="switch" data-toggle="motion" aria-checked="${SETTINGS.motion === 'on'}" aria-label="Title motion"><i></i></button>
        </div>
        <div class="row">
          <div class="r-label">Title speed<small>How fast that drift runs.</small></div>
          <div class="tabs" style="margin:0">
            ${[['slow', 'Slow'], ['normal', 'Normal'], ['fast', 'Fast']].map(([id, name]) => `<button class="tab" data-speed="${id}" aria-selected="${SETTINGS.titlespeed === id}">${name}</button>`).join('')}
          </div>
        </div>
        <div class="row">
          <div class="r-label">Living art wall<small>The cover wall leans with the cursor and drifts in 3D.</small></div>
          <button class="switch" role="switch" data-toggle="bg3d" aria-checked="${SETTINGS.bg3d !== 'off'}" aria-label="Living art wall"><i></i></button>
        </div>
        <div class="row">
          <div class="r-label">CRT scanlines<small>A faint scanline pass over the whole arcade.</small></div>
          <button class="switch" role="switch" data-toggle="scanlines" aria-checked="${SETTINGS.scanlines === 'on'}" aria-label="Scanlines"><i></i></button>
        </div>
      </div>
      <div class="panel">
        <h3>Interface</h3>
        <div class="row">
          <div class="r-label">Pixel cursor<small>Swaps the pointer for a chunky pixel arrow.</small></div>
          <button class="switch" role="switch" data-toggle="cursor" aria-checked="${SETTINGS.cursor === 'pixel'}" aria-label="Pixel cursor"><i></i></button>
        </div>
        <div class="row">
          <div class="r-label">Solid dock<small>Drops the frosted glass and makes the taskbar flat.</small></div>
          <button class="switch" role="switch" data-toggle="solid" aria-checked="${SETTINGS.solid}" aria-label="Solid dock"><i></i></button>
        </div>
        <div class="row">
          <div class="r-label">Default browser<small>Used every time you launch the hidden browser.</small></div>
          <div class="tabs" style="margin:0">
            ${allBrowsers().map((b) => `<button class="tab" data-default-browser="${esc(b.id)}" aria-selected="${SETTINGS.browser === b.id}">${esc(b.name)}</button>`).join('')}
          </div>
        </div>
      </div>`;
  } else if (tab === 'general') {
    body = `
      <div class="panel">
        <h3>Where it opens</h3>
        <p class="hint">The page Fluxus lands on when there is nothing to restore.</p>
        <div class="row">
          <div class="r-label">Landing page<small>Also the fallback when "Remember last session" is off.</small></div>
          <div class="tabs" style="margin:0">
            ${[['home', 'Home'], ['games', 'Games'], ['youtube', 'YouTube'], ['music', 'Music'], ['fmhy', 'FMHY']].map(([id, name]) => `<button class="tab" data-landing="${id}" aria-selected="${SETTINGS.landing === id}">${name}</button>`).join('')}
          </div>
        </div>
      </div>
      <div class="panel">
        <h3>Playing</h3>
        <p class="hint">Small things that make a session less annoying.</p>
        <div class="row">
          <div class="r-label">Keep the screen awake<small>Holds a screen wake lock while a game is open, so the display does not sleep mid-run.</small></div>
          <button class="switch" role="switch" data-toggle="awake" aria-checked="${SETTINGS.awake}" aria-label="Keep screen awake"><i></i></button>
        </div>
        <div class="row">
          <div class="r-label">Open games in a new tab<small>Game cards launch straight into their own tab instead of the in-page player.</small></div>
          <button class="switch" role="switch" data-toggle="newTabGames" aria-checked="${SETTINGS.newTabGames}" aria-label="Open games in a new tab"><i></i></button>
        </div>
      </div>
      <div class="panel">
        <h3>Reset</h3>
        <p class="hint">Puts every setting back to its default. Saves, playlists and the game list cache are left alone.</p>
        <button class="btn sm" data-sact="reset-settings">${icon('reload')} Reset settings</button>
      </div>`;
  } else if (tab === 'privacy') {
    let bytes = 0;
    store.keys().forEach((k) => { bytes += k.length + String(localStorage.getItem(k) || '').length; });
    const saves = store.keys().filter((k) => k.startsWith('st4.save.')).length;
    body = `
      <div class="panel">
        <h3>Panic button</h3>
        <p class="hint">Slams a decoy page over the arcade and rewrites the tab title. Press the same combo again to come back.</p>
        <div class="row">
          <div class="r-label">Enable panic<small>Works from any page, modals included.</small></div>
          <button class="switch" role="switch" data-toggle="panic" aria-checked="${SETTINGS.panic}" aria-label="Panic button"><i></i></button>
        </div>
        <div class="row">
          <div class="r-label">Panic key<small>The combo that fires it.</small></div>
          <div class="tabs" style="margin:0">
            ${PANIC_KEYS.map((k) => `<button class="tab" data-panic-key="${k.id}" aria-selected="${SETTINGS.panicKey === k.id}">${esc(k.name)}</button>`).join('')}
          </div>
        </div>
        <div class="row">
          <div class="r-label">Decoy page<small>What the screen turns into.</small></div>
          <div class="tabs" style="margin:0">
            ${PANIC_DECOYS.map((d) => `<button class="tab" data-panic-decoy="${d.id}" aria-selected="${SETTINGS.panicDecoy === d.id}">${esc(d.name)}</button>`).join('')}
          </div>
        </div>
        <div class="row">
          <div class="r-label">Test it<small>Drops the decoy now. Same key brings you back.</small></div>
          <button class="btn sm" data-sact="panic-now">${icon('shield')} Panic now</button>
        </div>
      </div>
      <div class="panel">
        <h3>Cloak tab</h3>
        <p class="hint">Wears another site's real favicon and the tab title that goes with it, so the tab strip reads as schoolwork. Tooltips stay hidden and the status bar never names a link.</p>
        <div class="row">
          <div class="r-label">Enable cloak<small>Applies instantly and sticks between visits.</small></div>
          <button class="switch" role="switch" data-toggle="cloak" aria-checked="${SETTINGS.cloak}" aria-label="Cloak tab"><i></i></button>
        </div>
        <div class="row">
          <div class="r-label">Hide hover details<small>Drops tooltips and blanks the link preview, so hovering never names a site. Always on while the cloak is on.</small></div>
          <button class="switch" role="switch" data-toggle="hoverCloak" aria-checked="${SETTINGS.cloak || SETTINGS.hoverCloak}" ${SETTINGS.cloak ? 'disabled' : ''} aria-label="Hide hover details"><i></i></button>
        </div>
        <div class="row">
          <div class="r-label">Disguise<small>Pick the tab you want to look like.</small></div>
          <div class="tabs" style="margin:0">
            ${CLOAKS.map((c) => `<button class="tab" data-cloak-preset="${c.id}" aria-selected="${SETTINGS.cloakPreset === c.id}">${CLOAK_ICONS[c.id] ? `<img class="tab-ico" src="${CLOAK_ICONS[c.id]}" alt="" width="14" height="14">` : ''}${esc(c.name)}</button>`).join('')}
          </div>
        </div>
        ${SETTINGS.cloakPreset === 'custom' ? `
        <div class="field-row">
          <div class="search-wrap">
            ${icon('doc')}
            <input id="cloakInput" type="text" maxlength="60" placeholder="Custom tab title" value="${esc(SETTINGS.cloakCustom)}">
            <button class="btn sm" data-cloak-custom>Set</button>
          </div>
        </div>` : ''}
      </div>
      <div class="panel">
        <h3>Privacy</h3>
        <p class="hint">Everything stays on this device. No analytics, no accounts, no remote logging.</p>
        <div class="row">
          <div class="r-label">Cache stash lists<small>Keeps game lists for 6 hours so stashes open instantly.</small></div>
          <button class="switch" role="switch" data-toggle="cache" aria-checked="${SETTINGS.cache}" aria-label="Cache stashes"><i></i></button>
        </div>
        <div class="row">
          <div class="r-label">Remember last session<small>Restores your last opened page when you come back.</small></div>
          <button class="switch" role="switch" data-toggle="remember" aria-checked="${SETTINGS.remember}" aria-label="Remember session"><i></i></button>
        </div>
        <div class="row">
          <div class="r-label">Clear on exit<small>Wipes saves, cache and settings the next time Fluxus opens after this tab closes. Refreshing the page is not a close.</small></div>
          <button class="switch" role="switch" data-toggle="clearExit" aria-checked="${SETTINGS.clearExit}" aria-label="Clear on exit"><i></i></button>
        </div>
        <div class="row">
          <div class="r-label">Quiet history<small>Each jump replaces the last one, so the back button keeps no trail of what was opened.</small></div>
          <button class="switch" role="switch" data-toggle="quiet" aria-checked="${SETTINGS.quiet}" aria-label="Quiet history"><i></i></button>
        </div>
        <div class="row">
          <div class="r-label">Frame lockdown<small>Sandboxed frames, no referrer, no opener back to this tab.</small></div>
          <span class="stat">always on</span>
        </div>
      </div>
      <div class="panel">
        <h3>Game pages</h3>
        <p class="hint">A game page can wear a school name while still showing the real one inside the page.</p>
        <div class="row">
          <div class="r-label">School titles on game pages<small>The tab strip reads a random school document — "Lab Report Draft - Google Docs" — while the player header still shows the game. Each game keeps the same name between visits.</small></div>
          <button class="switch" role="switch" data-toggle="gameCloak" aria-checked="${SETTINGS.gameCloak}" aria-label="School titles on game pages"><i></i></button>
        </div>
        <div class="row">
          <div class="r-label">Hide game names in the address bar<small>Game links become short opaque codes and the map from code to game stays in this browser. Switched on automatically while the tab cloak is on.</small></div>
          <button class="switch" role="switch" data-toggle="hideRoute" aria-checked="${SETTINGS.hideRoute}" aria-label="Hide game names in the address bar"><i></i></button>
        </div>
        <div class="row">
          <div class="r-label">Opaque links now<small>${hideRoutes() ? 'On — the address bar shows a code instead of a game name.' : 'Off — the address bar still spells out the game.'}</small></div>
          <span class="stat">${hideRoutes() ? 'active' : 'off'}</span>
        </div>
      </div>
      <div class="panel">
        <h3>What this cannot hide</h3>
        <p class="hint">A page can only control itself. DNS lookups, TLS names, device management agents and screen recording all sit below the browser, and no script can mask them. What Fluxus does control: no referrer is sent to the CDNs, no third-party logos or analytics are fetched, frames are sandboxed with no route back into this tab, and quiet history keeps the back button clean. Point the browser tab at about:blank and the tab strip shows nothing either.</p>
      </div>
      <div class="panel">
        <h3>Local data</h3>
        <p class="hint">${fmt(Math.round(bytes / 1024))} KB stored &middot; ${saves} game save${saves === 1 ? '' : 's'}</p>
        <div class="tabs" style="margin:0">
          <button class="btn sm" data-sact="clear-saves">Clear game saves</button>
          <button class="btn sm" data-sact="clear-cache">Clear stash cache</button>
          <button class="btn sm" data-sact="wipe">Wipe everything</button>
        </div>
      </div>`;
  } else if (tab === 'suggestions') {
    body = formPanel('suggestions', 'Suggestions', 'Games, stashes, features — drop it in the form and it goes on the board.');
  } else {
    body = formPanel('help', 'Need help?', 'Broken game, dead mirror or a save that will not load? File it in the bug form and it gets looked at.');
  }
  return `
    <div class="tabs" role="tablist">
      ${tabs.map((pair) => `<button class="tab" role="tab" data-stab="${pair[0]}" aria-selected="${tab === pair[0]}">${esc(pair[1])}</button>`).join('')}
    </div>
    ${body}`;
}

function wireSettings(container, rerender) {
  container.onclick = (e) => {
    const theme = e.target.closest('[data-theme-opt]');
    if (theme) { SETTINGS.theme = theme.dataset.themeOpt; SETTINGS.themePicked = true; saveSettings(); applySettings(); rerender(); return; }
    const tab = e.target.closest('[data-stab]');
    if (tab) {
      state.settingsTab = tab.dataset.stab;
      if (!window.__FLUX_LAUNCHED) {
        const next = '#/settings?tab=' + state.settingsTab;
        if (location.hash !== next) history.replaceState(null, '', next);
      }
      rerender();
      return;
    }
    const toggle = e.target.closest('[data-toggle]');
    if (toggle) {
      const key = toggle.dataset.toggle;
      if (key === 'motion') SETTINGS.motion = SETTINGS.motion === 'on' ? 'off' : 'on';
      if (key === 'scanlines') SETTINGS.scanlines = SETTINGS.scanlines === 'on' ? 'off' : 'on';
      if (key === 'cache') SETTINGS.cache = !SETTINGS.cache;
      if (key === 'remember') SETTINGS.remember = !SETTINGS.remember;
      if (key === 'clearExit') SETTINGS.clearExit = !SETTINGS.clearExit;
      if (key === 'quiet') SETTINGS.quiet = !SETTINGS.quiet;
      if (key === 'cursor') SETTINGS.cursor = SETTINGS.cursor === 'pixel' ? 'default' : 'pixel';
      if (key === 'solid') SETTINGS.solid = !SETTINGS.solid;
      if (key === 'panic') SETTINGS.panic = !SETTINGS.panic;
      if (key === 'cloak') SETTINGS.cloak = !SETTINGS.cloak;
      if (key === 'hoverCloak') SETTINGS.hoverCloak = !SETTINGS.hoverCloak;
      if (key === 'gameCloak') SETTINGS.gameCloak = !SETTINGS.gameCloak;
      if (key === 'hideRoute') SETTINGS.hideRoute = !SETTINGS.hideRoute;
      if (key === 'docklabels') SETTINGS.docklabels = SETTINGS.docklabels === 'on' ? 'off' : 'on';
      if (key === 'glow') SETTINGS.glow = SETTINGS.glow === 'on' ? 'off' : 'on';
      if (key === 'bg3d') SETTINGS.bg3d = SETTINGS.bg3d === 'off' ? 'on' : 'off';
      if (key === 'awake') SETTINGS.awake = !SETTINGS.awake;
      if (key === 'newTabGames') SETTINGS.newTabGames = !SETTINGS.newTabGames;
      saveSettings(); applySettings(); rerender(); return;
    }
    const accent = e.target.closest('[data-accent]');
    if (accent) { SETTINGS.accent = accent.dataset.accent; saveSettings(); applySettings(); rerender(); return; }
    const bgMode = e.target.closest('[data-bgmode]');
    if (bgMode) {
      SETTINGS.bg = bgMode.dataset.bgmode;
      if (SETTINGS.bg === 'image' && !SETTINGS.bgImage) toast('ADD AN IMAGE FIRST', 'err');
      saveSettings(); applySettings(); rerender(); return;
    }
    const dim = e.target.closest('[data-bgdim]');
    if (dim) { SETTINGS.bgDim = Number(dim.dataset.bgdim); saveSettings(); applySettings(); rerender(); return; }
    const radius = e.target.closest('[data-radius-opt]');
    if (radius) { SETTINGS.radius = radius.dataset.radiusOpt; saveSettings(); applySettings(); rerender(); return; }
    const density = e.target.closest('[data-density-opt]');
    if (density) { SETTINGS.density = density.dataset.densityOpt; saveSettings(); applySettings(); rerender(); return; }
    const navOpt = e.target.closest('[data-nav-opt]');
    if (navOpt) { SETTINGS.navpos = navOpt.dataset.navOpt; saveSettings(); applySettings(); renderDock(); rerender(); toast('TASKBAR ' + (SETTINGS.navpos === 'left' ? 'LEFT' : 'BOTTOM')); return; }
    const typeOpt = e.target.closest('[data-type-opt]');
    if (typeOpt) { SETTINGS.typepair = typeOpt.dataset.typeOpt; saveSettings(); applySettings(); rerender(); return; }
    const landing = e.target.closest('[data-landing]');
    if (landing) { SETTINGS.landing = landing.dataset.landing; saveSettings(); rerender(); toast('LANDS ON ' + landing.textContent.toUpperCase()); return; }
    const speed = e.target.closest('[data-speed]');
    if (speed) { SETTINGS.titlespeed = speed.dataset.speed; saveSettings(); applySettings(); rerender(); return; }
    const panicKey = e.target.closest('[data-panic-key]');
    if (panicKey) { SETTINGS.panicKey = panicKey.dataset.panicKey; saveSettings(); rerender(); return; }
    const panicDecoy = e.target.closest('[data-panic-decoy]');
    if (panicDecoy) { SETTINGS.panicDecoy = panicDecoy.dataset.panicDecoy; saveSettings(); rerender(); return; }
    const cloakPreset = e.target.closest('[data-cloak-preset]');
    if (cloakPreset) { SETTINGS.cloakPreset = cloakPreset.dataset.cloakPreset; saveSettings(); applySettings(); rerender(); return; }
    if (e.target.closest('[data-cloak-custom]')) {
      const input = $('#cloakInput', container);
      SETTINGS.cloakCustom = ((input && input.value) || '').trim();
      saveSettings(); applySettings(); rerender(); toast('TAB TITLE SET'); return;
    }
    if (e.target.closest('[data-bgurl]')) {
      const input = $('#bgUrl', container);
      const val = ((input && input.value) || '').trim();
      if (!/^https?:\/\//.test(val)) { toast('PASTE A FULL IMAGE URL', 'err'); return; }
      SETTINGS.bgImage = val; SETTINGS.bg = 'image';
      saveSettings(); applySettings(); rerender(); toast('BACKGROUND SET'); return;
    }
    if (e.target.closest('[data-bgclear]')) {
      SETTINGS.bgImage = '';
      if (SETTINGS.bg === 'image') SETTINGS.bg = 'drift';
      saveSettings(); applySettings(); rerender(); toast('BACKGROUND CLEARED'); return;
    }
    const def = e.target.closest('[data-default-browser]');
    if (def) { SETTINGS.browser = def.dataset.defaultBrowser; saveSettings(); rerender(); toast('DEFAULT BROWSER: ' + def.textContent); return; }
    const link = e.target.closest('[data-link-form]');
    if (link) {
      const kind = link.dataset.linkForm;
      const input = $('#formInput-' + kind, container);
      const val = ((input && input.value) || '').trim();
      if (!/^https?:\/\//.test(val)) { toast('PASTE A VALID FORM URL', 'err'); return; }
      if (/^https?:\/\/forms\.gle\//.test(val)) { toast('SHORT LINK — OPEN IT, THEN PASTE THE FULL URL', 'err'); return; }
      SETTINGS.forms[kind] = formEmbedUrl(val); saveSettings(); rerender(); toast('FORM LINKED'); return;
    }
    const unlink = e.target.closest('[data-unlink-form]');
    if (unlink) { SETTINGS.forms[unlink.dataset.unlinkForm] = ''; saveSettings(); rerender(); return; }
    const act = e.target.closest('[data-sact]');
    if (act) {
      const a = act.dataset.sact;
      if (a === 'clear-saves') {
        store.keys().filter((k) => k.startsWith('st4.save.')).forEach((k) => localStorage.removeItem(k));
        toast('GAME SAVES CLEARED');
      }
      if (a === 'clear-cache') {
        store.keys().filter((k) => k.startsWith('st4.cache.')).forEach((k) => localStorage.removeItem(k));
        STASH_MEM.clear();
        toast('STASH CACHE CLEARED');
      }
      if (a === 'panic-now') { setPanic(true); return; }
      if (a === 'reset-settings') {
        SETTINGS = Object.assign({}, JSON.parse(JSON.stringify(DEFAULT_SETTINGS)), { forms: SETTINGS.forms });
        saveSettings(); applySettings(); renderDock();
        toast('SETTINGS RESET');
        rerender();
        return;
      }
      if (a === 'wipe') {
        store.keys().forEach((k) => localStorage.removeItem(k));
        SETTINGS = JSON.parse(JSON.stringify(DEFAULT_SETTINGS));
        applySettings();
        renderDock();
        STASH_MEM.clear();
        toast('LOCAL DATA WIPED');
      }
      rerender();
    }
  };
  // the three text fields in here are one-word actions, so Enter should commit
  container.onkeydown = (e) => {
    if (e.key !== 'Enter' || !e.target.matches('input')) return;
    const id = e.target.id;
    const sel = id === 'bgUrl' ? '[data-bgurl]'
      : id === 'cloakInput' ? '[data-cloak-custom]'
        : id.indexOf('formInput-') === 0 ? '[data-link-form="' + id.slice(10) + '"]' : '';
    const btn = sel && container.querySelector(sel);
    if (btn) { e.preventDefault(); btn.click(); }
  };
  container.onchange = (e) => {
    const el = e.target;
    if (el.id === 'accentPick') {
      SETTINGS.accentCustom = el.value;
      SETTINGS.accent = 'custom';
      saveSettings(); applySettings(); rerender();
      return;
    }
    if (el.id === 'bgFile') {
      const file = el.files && el.files[0];
      if (!file) return;
      if (!/^image\//.test(file.type)) { toast('THAT IS NOT AN IMAGE', 'err'); return; }
      if (file.size > 1.5 * 1024 * 1024) { toast('TOO BIG — KEEP IT UNDER 1.5 MB', 'err'); return; }
      const reader = new FileReader();
      reader.onload = () => {
        SETTINGS.bgImage = String(reader.result || '');
        SETTINGS.bg = 'image';
        if (!store.set('settings', SETTINGS)) { toast('STORAGE FULL — USE A URL INSTEAD', 'err'); return; }
        applySettings(); rerender(); toast('BACKGROUND UPLOADED');
      };
      reader.readAsDataURL(file);
    }
  };
}

function renderSettings(tab) {
  state.settingsTab = tab || state.settingsTab || 'appearance';
  const view = $('#view');
  view.innerHTML = `
    <div class="page-head">
      <div>
        <div class="eyebrow">config</div>
        <h1 class="page-title">Settings</h1>
        <p class="page-sub">Themes, colors, backgrounds, cloak and panic. Every change saves the moment you flip it.</p>
      </div>
      <span class="chip">v${CONFIG.version}</span>
    </div>
    <div id="settingsBody">${settingsHTML(state.settingsTab)}</div>
    <footer class="legal"><span>local only</span><span>fluxus v${esc(CONFIG.version)} · ${esc(CREDITS.owner)}</span></footer>`;
  const rerender = () => {
    const body = $('#settingsBody');
    if (!body) return;
    body.innerHTML = settingsHTML(state.settingsTab);
    wireSettings(body, rerender);
  };
  wireSettings($('#settingsBody'), rerender);
}

function openSettingsModal() {
  state.settingsTab = state.settingsTab || 'appearance';
  openModal({
    title: 'Settings',
    wide: true,
    body: `<div id="settingsModalBody">${settingsHTML(state.settingsTab)}</div>`
  });
  const rerender = () => {
    const body = $('#settingsModalBody');
    if (!body) return;
    body.innerHTML = settingsHTML(state.settingsTab);
    wireSettings(body, rerender);
  };
  wireSettings($('#settingsModalBody'), rerender);
}
/* ================= router ================= */
const state = { settingsTab: 'appearance', token: 0, baseline: {}, last: null };
let railActions = {};

// about:blank documents report the opener's URL and blob: documents must not
// reload, so a launched copy keeps its route in memory and never touches history.
let LAUNCH_ROUTE = '';
const currentHash = () => (window.__FLUX_LAUNCHED ? LAUNCH_ROUTE : location.hash) || '';

function parseRoute() {
  const raw = currentHash().replace(/^#\/?/, '');
  const [path, qs] = raw.split('?');
  const seg = path.split('/').filter(Boolean).map((s) => { try { return decodeURIComponent(s); } catch (e) { return s; } });
  return { seg, q: new URLSearchParams(qs || '') };
}

// Quiet history: each jump replaces the last entry, so the back button keeps no
// trail of which games were opened.
function goHash(target) {
  const next = String(target || '#/home');
  if (window.__FLUX_LAUNCHED) { LAUNCH_ROUTE = next; render(); return; }
  if (SETTINGS.quiet) location.replace(next);
  else location.hash = next;
}

function render() {
  const token = ++state.token;
  const { seg, q } = parseRoute();
  const root = seg[0] || 'home';
  const immersive = root === 'play' || root === 'browse' || root === 'p';
  document.body.classList.toggle('immersive', immersive);
  document.body.classList.toggle('brand-off', root !== 'home');
  syncBg();
  if (immersive) document.body.classList.toggle('rail-open', store.get('railOpen', window.innerWidth > 720));
  const stage = $('#stage');
  if (!immersive) { stage.classList.add('hide'); stage.innerHTML = ''; }
  setDockActive(root, seg);
  applyCloak();
  closeModal();
  window.scrollTo(0, 0);
  if (!immersive && SETTINGS.remember) store.set('last', { hash: currentHash() || '#/home', t: Date.now() });

  switch (root) {
    case 'games': renderGames(); break;
    case 'tools': renderTools(); break;
    case 'jikan': renderJikan(); break;
    case 'fmhy': renderFmhy(seg[1]); break;
    case 'stash': renderStash(seg[1]); break;
    case 'browser': renderBrowserPage(); break;
    case 'youtube': renderYouTube(); break;
    case 'music': renderMusic(); break;
    case 'settings': renderSettings(q.get('tab') || undefined); break;
    case 'credits': renderCredits(); break;
    case 'play': renderPlayer(seg[1], seg[2], q, token); break;
    case 'p': {
      const key = routeMap()[seg[1]];
      if (key) { const parts = String(key).split('/'); renderPlayer(parts[0], parts.slice(1).join('/'), q, token); }
      else renderLostLink();
      break;
    }
    case 'browse': renderBrowse(seg[1], q, token); break;
    default: renderHome();
  }
  if (!immersive) {
    const view = $('#view');
    view.classList.remove('enter');
    void view.offsetWidth;
    view.classList.add('enter');
  }
  if (root === 'home') startTitleDrift();
  syncSnow();
  musPaintBar();
  musPaintMini();
}

/* ================= title motion ================= */
function startTitleDrift() {
  const node = $('.title');
  if (!node) return;
  if (node._raf) cancelAnimationFrame(node._raf);
  node._raf = 0;
  const reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  const reset = () => { node.style.transform = ''; node._raf = 0; };
  if (reduce || SETTINGS.motion === 'off') { reset(); return; }
  // Compositor-only motion: the layer is rasterised once and translated by whole
  // device pixels, so the glyphs stay pixel-crisp and the frame costs nothing.
  const snap = (v) => {
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    return Math.round(v * dpr) / dpr;
  };
  const t0 = performance.now();
  const step = (now) => {
    if (!node.isConnected) { node._raf = 0; return; }
    if (SETTINGS.motion === 'off') { reset(); return; }
    const rate = SETTINGS.titlespeed === 'slow' ? 0.55 : SETTINGS.titlespeed === 'fast' ? 1.75 : 1;
    const t = ((now - t0) / 1000) * rate;
    const x = snap(Math.sin(t * 0.5) * 5 + Math.sin(t * 0.23) * 2.5);
    const y = snap(Math.cos(t * 0.37) * 4 + Math.sin(t * 0.17) * 1.5);
    node.style.transform = 'translate3d(' + x + 'px,' + y + 'px,0)';
    node._raf = requestAnimationFrame(step);
  };
  node._raf = requestAnimationFrame(step);
}

/* ================= rail ================= */
function setRail(items, opts) {
  opts = opts || {};
  const rail = $('#rail');
  rail.innerHTML = `
    <button class="rail-btn rail-toggle" data-rail="toggle" title="Collapse or expand the rail">
      ${icon('menu')}<span class="label">Menu</span>
    </button>
    <div class="rail-head">${esc(opts.title || 'session')}</div>
    ${items.map((it) => `<button class="rail-btn ${it.cls || ''}" data-rail="${it.id}" title="${esc(it.label)}">${icon(it.icon)}<span class="label">${esc(it.label)}</span></button>`).join('')}
    <div class="rail-spacer"></div>
    <div class="rail-divider"></div>
    <div class="rail-bottom">
      <button class="rail-btn" data-rail="settings" title="Settings">${icon('gear')}<span class="label">Settings</span></button>
    </div>`;
  rail.onclick = (e) => {
    const btn = e.target.closest('[data-rail]');
    if (!btn) return;
    const action = btn.dataset.rail;
    if (action === 'toggle') {
      document.body.classList.toggle('rail-open');
      store.set('railOpen', document.body.classList.contains('rail-open'));
      return;
    }
    if (action === 'settings') { openSettingsModal(); return; }
    const fn = railActions[action];
    if (fn) fn();
  };
}

// Frames get their own origin but no way back into this tab: no top navigation,
// no opener, no referrer.
const FRAME_SANDBOX = 'allow-scripts allow-same-origin allow-forms allow-popups allow-popups-to-escape-sandbox allow-pointer-lock allow-modals allow-downloads allow-presentation allow-orientation-lock';

function stageShell(label, meta, extra) {
  return `<div class="stage-bar">
      <span class="dot"></span><span>${esc(label)}</span>
      <span class="meta">${esc(meta || '')}</span>
    </div>${extra || ''}`;
}

function fallbackPanel(title, text, actions) {
  return `<div class="stage-fallback"><div>
    <div class="eyebrow">${esc(title)}</div>
    <p style="max-width:52ch;margin:14px auto">${esc(text)}</p>
    <div class="home-actions" style="justify-content:center">${actions || ''}</div>
  </div></div>`;
}

/* ================= save system ================= */
const SAVE_PREFIX = 'save.';
const saveKey = (stashId, gid) => SAVE_PREFIX + stashId + '.' + gid;
const loadSave = (stashId, gid) => store.get(saveKey(stashId, gid), null);

function rawStorage() {
  const out = {};
  try {
    for (let i = 0; i < localStorage.length; i++) {
      const k = localStorage.key(i);
      if (k && !k.startsWith(PREFIX)) out[k] = localStorage.getItem(k);
    }
  } catch (e) {}
  return out;
}
function diffFromBaseline() {
  const now = rawStorage();
  const out = {};
  Object.keys(now).forEach((k) => { if (state.baseline[k] !== now[k]) out[k] = now[k]; });
  return out;
}
function restoreScript(keys) {
  const json = JSON.stringify(keys).replace(/</g, '\\u003c');
  return '<script>try{var __s=' + json + ';for(var k in __s){localStorage.setItem(k,__s[k])}}catch(e){}<\/script>';
}

// A few builds pick their renderer from their own fragment (Construct exports
// fall back to WebGL 2 at #webgl) and cannot reload a blob URL to get there.
const frameSrc = (game, url) => game.hash
  ? url.split('#')[0] + '#' + String(game.hash).replace(/^#/, '')
  : url;

/* release assets land as octet-stream attachments with no CORS header, so they
   cannot be framed or fetched from github.com directly. The mirrors re-serve the
   same bytes with Access-Control-Allow-Origin, which lets us pull a Blob and
   frame it locally - the file never has to be downloaded by hand. */
const ASSET_MIRRORS = ['https://gh-proxy.com/', 'https://ghproxy.net/'];
const assetMirrors = (url) => ASSET_MIRRORS.map((m) => m + url);
const assetUrls = (game) => (game.asset ? assetMirrors(game.asset) : []);

/* Unity and friends resolve their own asset paths against document.URL, and a
   blob: document cannot be a base ("Failed to construct 'URL': Invalid URL").
   Give the frame a real http(s) base and let document.URL report it too. The
   body is spliced as Blob parts, so a 1.6 GB build is never read into a string. */
const urlShim = (url) => '<script>(function(){try{Object.defineProperty(document,"URL",{configurable:true,get:function(){return ' +
  JSON.stringify(url) + '}})}catch(e){}})()<\/script>';

async function withFrameBase(blob, url) {
  const head = await blob.slice(0, 8192).text();
  const anchor = head.match(/<head[^>]*>/i) || head.match(/<html[^>]*>/i);
  const shim = '<base href="' + esc(url) + '">' + urlShim(url);
  if (!anchor) return new Blob([shim, blob], { type: 'text/html' });
  const byteLen = new Blob([head.slice(0, anchor.index + anchor[0].length)]).size;
  return new Blob([blob.slice(0, byteLen), shim, blob.slice(byteLen)], { type: 'text/html' });
}

const STREAMED = new Map();
async function streamAsset(game, key) {
  if (key && STREAMED.has(key)) return { src: STREAMED.get(key), size: 0 };
  let lastErr;
  for (const url of assetUrls(game)) {
    try {
      const res = await fetch(url, { mode: 'cors' });
      if (!res.ok) throw new Error('http ' + res.status);
      // res.blob() spools to disk, so a 300 MB build never becomes a 300 MB string
      const blob = await res.blob();
      const head = await blob.slice(0, 400).text();
      if (!/<(?:!doctype|html|head|body|script|style|div|canvas|meta|title)/i.test(head)) throw new Error('not an html file');
      const src = URL.createObjectURL(await withFrameBase(blob, url));
      if (key) STREAMED.set(key, src);
      return { src, size: blob.size };
    } catch (err) { lastErr = err; }
  }
  throw lastErr || new Error('no mirror');
}

async function buildFrame(game, stash) {
  if (game.asset) {
    try {
      const got = await streamAsset(game, stash.id + ':' + game.id);
      return { src: frameSrc(game, got.src), mode: 'blob', note: got.size ? Math.round(got.size / 1048576) + ' MB via mirror' : 'mirror cache' };
    } catch (err) {
      return { fail: true, note: err && err.message };
    }
  }
  if (game.raw) return { src: frameSrc(game, game.url), mode: 'raw' };
  const save = loadSave(stash.id, game.id);
  let lastErr;
  for (const url of [game.url, game.alt].filter(Boolean)) {
    try {
      const got = await fetchTextAt(url, 25000);
      const text = got.text;
      // Some single-file games start straight into a <script>, so sniff wider.
      if (!/<(?:!doctype|html|head|body|script|style|div|canvas|meta|title|link)/i.test(text.slice(0, 2000))) throw new Error('not an html file');
      let doc = text;
      (game.strip || []).forEach((src) => { doc = doc.replace(new RegExp(src, 'gi'), ''); });
      (game.fix || []).forEach(([re, to]) => { doc = doc.replace(re, to); });
      // base off the mirror that answered, or the game's own assets 403 next;
      // a game kept outside its asset repo needs its own root instead
      const base = game.base || new URL('.', got.url).href;
      const hasBase = /<base[\s>]/i.test(doc);
      // a game that ships its own <base> points at jsDelivr too, so if we had to
      // come in through a mirror its assets will 403 on the same edge
      if (hasBase && got.url !== url) doc = doc.replace(/(<base[^>]+href=["'])([^"']+)(["'])/i, (m, a, href, c) => a + mirrorHost(href) + c);
      const inject = (hasBase ? '' : '<base href="' + base + '">') + urlShim(got.url) +
        (save && save.keys && Object.keys(save.keys).length ? restoreScript(save.keys) : '');
      if (/<head[^>]*>/i.test(doc)) doc = doc.replace(/<head[^>]*>/i, (m) => m + inject);
      else if (/<html[^>]*>/i.test(doc)) doc = doc.replace(/<html[^>]*>/i, (m) => m + inject);
      else doc = inject + doc;
      return { src: frameSrc(game, URL.createObjectURL(new Blob([doc], { type: 'text/html' }))), mode: 'blob' };
    } catch (err) { lastErr = err; }
  }
  return { src: frameSrc(game, game.url), mode: 'raw', note: lastErr && lastErr.message };
}

function saveGame(stash, game, quiet) {
  const keys = diffFromBaseline();
  const prev = loadSave(stash.id, game.id) || {};
  const rec = {
    app: 'fluxus',
    format: 1,
    stash: stash.id,
    stashName: stash.name,
    game: { id: game.id, name: game.name, url: game.url },
    savedAt: new Date().toISOString(),
    keys: Object.assign({}, prev.keys || {}, keys)
  };
  const ok = store.set(saveKey(stash.id, game.id), rec);
  const count = Object.keys(rec.keys).length;
  if (!quiet) {
    if (!ok) toast('SAVE FAILED — STORAGE FULL', 'err');
    else if (count) toast('SAVED ' + count + ' KEY' + (count === 1 ? '' : 'S') + ' FROM ' + game.name.toUpperCase());
    else toast('SAVED SNAPSHOT — NO LOCAL KEYS (CROSS-ORIGIN GAME)', 'err');
  }
  return rec;
}

function exportGame(stash, game) {
  const rec = saveGame(stash, game, true);
  const payload = {
    app: 'fluxus',
    format: 1,
    exportedAt: new Date().toISOString(),
    stash: { id: stash.id, name: stash.name },
    game: { id: game.id, name: game.name, url: game.url },
    progress: rec.keys || {},
    keys: Object.keys(rec.keys || {}).length
  };
  download(slug(stash.name) + '-' + slug(game.name) + '-save.json', JSON.stringify(payload, null, 2));
  toast('EXPORTED ' + slug(game.name) + '-save.json');
}

function importSave(file, stash, game, reload) {
  const reader = new FileReader();
  reader.onload = () => {
    try {
      const data = JSON.parse(String(reader.result));
      const keys = data.progress || data.keys || {};
      if (!keys || typeof keys !== 'object') throw new Error('no progress block');
      const targetStash = (data.stash && data.stash.id) || stash.id;
      const targetGame = (data.game && data.game.id) || game.id;
      const prev = loadSave(targetStash, targetGame) || {};
      store.set(saveKey(targetStash, targetGame), {
        app: 'fluxus',
        format: 1,
        stash: targetStash,
        stashName: (data.stash && data.stash.name) || stash.name,
        game: data.game || { id: game.id, name: game.name, url: game.url },
        savedAt: new Date().toISOString(),
        keys: Object.assign({}, prev.keys || {}, keys)
      });
      const n = Object.keys(keys).length;
      toast('IMPORTED ' + n + ' KEY' + (n === 1 ? '' : 'S'));
      if (reload) reload();
    } catch (err) {
      toast('IMPORT FAILED: ' + (err.message || 'bad json'), 'err');
    }
  };
  reader.readAsText(file);
}

function pickSaveFile(onFile) {
  const input = document.createElement('input');
  input.type = 'file';
  input.accept = 'application/json,.json';
  input.onchange = () => { if (input.files && input.files[0]) onFile(input.files[0]); };
  input.click();
}

/* ================= game player ================= */
function openGame(stash, gid) {
  if (SETTINGS.newTabGames) {
    const w = window.open(location.href.split('#')[0] + gameHref(stash.id, gid, 'detached=1'), '_blank');
    if (!w) { toast('POPUP BLOCKED — OPENING HERE', 'err'); goHash(gameHref(stash.id, gid)); }
    return;
  }
  goHash(gameHref(stash.id, gid));
}

function renderLostLink() {
  const stage = $('#stage');
  stage.classList.remove('hide');
  stage.innerHTML = stageShell('link expired', 'opaque code') +
    fallbackPanel('this link was made in another browser', 'Opaque game links are mapped on the device that created them. Open the game from the games page instead.', '<a class="btn sm" href="#/games">Games</a>');
  setRail([{ id: 'back', label: 'Games', icon: 'back' }], { title: 'link' });
  railActions = { back: () => goHash('#/games') };
}

/* some builds are hundreds of megabytes and only exist as release assets:
   there is nothing to fetch into a blob, so the player becomes a hand-off page */
function saveBuildFile(url, filename) {
  toast('FETCHING ' + filename.toUpperCase());
  fetch(url, { mode: 'cors' })
    .then((res) => { if (!res.ok) throw new Error('http ' + res.status); return res.blob(); })
    .then((blob) => {
      const href = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = href;
      a.download = filename;
      document.body.appendChild(a);
      a.click();
      a.remove();
      setTimeout(() => URL.revokeObjectURL(href), 60000);
      toast('SAVED ' + filename.toUpperCase());
    })
    .catch((err) => toast('DOWNLOAD FAILED — ' + (err.message || 'network'), 'err'));
}

function renderReleaseBuild(stash, game, detached) {
  const stage = $('#stage');
  const backHref = '#/stash/' + stash.id;
  const open = () => {
    if (!game.file) { window.open(game.download, '_blank', 'noopener'); return; }
    saveBuildFile(game.asset ? ASSET_MIRRORS[0] + game.asset : game.download, game.file);
  };
  const stream = () => {
    if (!game.asset) return;
    stage.innerHTML = stageShell(game.name, stash.name + ' \u00b7 pulling ' + game.size + ' through the mirror') +
      `<div class="stage-fallback"><div class="loading-line"><span class="blocks"><i></i><i></i><i></i></span> streaming ${esc(game.size)} &middot; the mirror hands over the whole build first</div></div>`;
    streamAsset(game, stash.id + ':' + game.id)
      .then(() => renderPlayer(stash.id, game.id, new URLSearchParams(detached ? 'detached=1' : ''), ++state.token))
      .catch(() => {
        renderReleaseBuild(stash, game, detached);
        toast('MIRROR DID NOT ANSWER \u2014 DOWNLOAD INSTEAD', 'err');
      });
  };
  setRail([
    { id: 'back', label: detached ? 'Close tab' : 'Back', icon: detached ? 'close' : 'back' },
    { id: 'stream', label: 'Stream it', icon: 'reload' },
    { id: 'get', label: game.file ? 'Download build' : 'Open release', icon: 'down' }
  ], { title: 'build' });
  railActions = {
    back: () => { if (detached && window.opener) window.close(); else goHash(backHref); },
    stream,
    get: open
  };
  stage.innerHTML = stageShell(game.name, stash.name + ' \u00b7 release build') +
    fallbackPanel(game.name + ' \u00b7 ' + game.size,
      (game.note ? game.note + ' ' : '') +
      (game.asset
        ? 'GitHub serves this build as a download and refuses to let a page frame it, so the mirror pulls it once and the player frames it here \u2014 nothing lands on your desktop.'
        : (game.why || 'This build lives in a GitHub release. Download it, then open the file in Chrome or Edge.')),
      (game.asset ? `<button class="btn sm" data-stream>Stream it here &middot; ${esc(game.size)}</button>` : '') +
      `<button class="btn sm" data-get>Download &middot; ${esc(game.size)}</button><a class="btn sm" href="${esc(backHref)}">Back to ${esc(stash.name)}</a>`);
  const btn = $('[data-get]', stage);
  if (btn) btn.onclick = open;
  const sbtn = $('[data-stream]', stage);
  if (sbtn) sbtn.onclick = stream;
}

async function renderPlayer(stashId, gid, q, token) {
  const detached = q.get('detached') === '1';
  const stash = findStash(stashId);
  const stage = $('#stage');
  stage.classList.remove('hide');
  const isTool = !!stash && stash.kind === 'tool';
  const items = [];
  if (!detached) items.push({ id: 'back', label: 'Back', icon: 'back' });
  if (!isTool) {
    items.push({ id: 'save', label: 'Save', icon: 'save' });
    items.push({ id: 'export', label: 'Export .json', icon: 'down' });
    items.push({ id: 'import', label: 'Import .json', icon: 'up' });
  }
  items.push({ id: 'reload', label: 'Reload', icon: 'reload' });
  items.push(detached
    ? { id: 'close', label: 'Close tab', icon: 'close' }
    : { id: 'newtab', label: 'Open in new tab', icon: 'ext' });
  items.push({ id: 'fullscreen', label: 'Fullscreen', icon: 'expand' });
  setRail(items, { title: isTool ? 'tool' : 'game' });
  stage.innerHTML = stageShell('loading', stash ? stash.name : '') +
    `<div class="stage-fallback"><div class="loading-line"><span class="blocks"><i></i><i></i><i></i></span> fetching from cdn</div></div>`;

  if (!stash) {
    stage.innerHTML = stageShell('unknown stash', '') + fallbackPanel('404', 'That stash is not in this build.', '<a class="btn sm" href="#/games">Back to games</a>');
    return;
  }

  let games = [];
  try { games = await getStashGames(stash); }
  catch (err) {
    stage.innerHTML = stageShell(stash.name, 'cdn offline') +
      fallbackPanel('cdn did not answer', err.message || 'network error', '<button class="btn sm" data-retry>Retry</button><a class="btn sm" href="#/games">Back</a>');
    const r = $('[data-retry]', stage);
    if (r) r.onclick = () => renderPlayer(stashId, gid, q, ++state.token);
    return;
  }
  if (token !== state.token) return;

  const game = games.find((g) => String(g.id) === String(gid)) ||
    games.find((g) => slug(g.name) === String(gid)) ||
    games.find((g) => String(g.id) === String(gid).replace(/[^0-9a-z.-]/gi, ''));
  if (!game) {
    stage.innerHTML = stageShell(stash.name, 'not found') +
      fallbackPanel('game not found', 'That game is no longer in the stash manifest.', '<a class="btn sm" href="#/stash/' + esc(stash.id) + '">Back to ' + esc(stash.name) + '</a>');
    return;
  }
  // release-only builds land on the hand-off page unless the mirror already
  // handed the build over this session, in which case the frame takes over
  if (game.download && !(game.asset && STREAMED.has(stash.id + ':' + game.id))) {
    renderReleaseBuild(stash, game, detached);
    return;
  }

  state.baseline = rawStorage();
  stage.innerHTML = stageShell(game.name, stash.name + ' · loading frame', '');
  const frame = document.createElement('iframe');
  frame.id = 'frame';
  frame.setAttribute('allow', 'fullscreen; autoplay; gamepad; clipboard-write; camera; microphone; xr-spatial-tracking');
  frame.setAttribute('sandbox', FRAME_SANDBOX);
  frame.referrerPolicy = 'no-referrer';
  frame.onload = () => {
    const bar = $('.stage-bar .meta', stage);
    if (bar) bar.textContent = stash.name + ' · ' + (frame.dataset.mode === 'blob' ? 'local save bridge' : 'cdn frame');
  };
  stage.appendChild(frame);

  let built;
  try { built = await buildFrame(game, stash); }
  catch (err) { built = { src: 'about:blank', mode: 'raw', note: err.message }; }
  if (token !== state.token) return;
  if (built.fail) {
    stage.innerHTML = '';
    renderReleaseBuild(stash, game, detached);
    toast('MIRROR DID NOT ANSWER — DOWNLOAD INSTEAD', 'err');
    return;
  }
  frame.dataset.mode = built.mode;
  frame.src = built.src;
  const bar = $('.stage-bar .meta', stage);
  if (bar) bar.textContent = stash.name + ' · ' + (built.mode === 'blob' ? 'save bridge on' : 'raw cdn');
  if (built.mode === 'raw' && built.note) toast('FRAME LOADED RAW: ' + built.note, 'err');

  railActions = {
    back: () => {
      if (stashMemo.id === stash.id) stashMemo.restore = true;
      goHash(stash.route || ('#/stash/' + stash.id));
    },
    save: () => saveGame(stash, game),
    export: () => exportGame(stash, game),
    import: () => pickSaveFile((f) => importSave(f, stash, game, () => renderPlayer(stashId, gid, q, ++state.token))),
    reload: () => renderPlayer(stashId, gid, q, ++state.token),
    newtab: () => {
      saveGame(stash, game, true);
      const url = location.href.split('#')[0] + gameHref(stash.id, game.id, 'detached=1');
      const w = window.open(url, '_blank');
      if (!w) { toast('POPUP BLOCKED — RELOADED HERE', 'err'); renderPlayer(stashId, gid, q, ++state.token); }
    },
    close: () => { if (window.opener) window.close(); else goHash('#/games'); },
    fullscreen: () => toggleFullscreen(stage)
  };
}

function toggleFullscreen(el) {
  if (!document.fullscreenElement) {
    (el.requestFullscreen ? el.requestFullscreen() : Promise.reject()).catch(() => toast('FULLSCREEN BLOCKED', 'err'));
  } else {
    document.exitFullscreen().catch(() => {});
  }
}

/* ================= hidden browser ================= */
function renderBrowse(bid, q, token) {
  const browser = findBrowser(bid) || findBrowser(SETTINGS.browser) || CONFIG.browsers[0];
  const mirror = Math.max(0, Math.min(browser.urls.length - 1, Number(q.get('m') || 0) || 0));
  const target = browser.urls[mirror];
  const stage = $('#stage');
  stage.classList.remove('hide');
  const actions = [
    { id: 'back', label: 'Back', icon: 'back' },
    { id: 'change', label: 'Change browser', icon: 'shuffle' },
    { id: 'aboutblank', label: 'Open in about:blank', icon: 'ext' },
    { id: 'reload', label: 'Reload', icon: 'reload' },
    { id: 'fullscreen', label: 'Fullscreen', icon: 'expand' }
  ];
  if (browser.urls.length > 1) {
    actions.splice(2, 0, { id: 'mirror', label: 'Mirror ' + (mirror + 1) + '/' + browser.urls.length, icon: 'shuffle' });
  }
  setRail(actions, { title: 'browser' });
  stage.innerHTML = stageShell(browser.name, 'hidden url · loading', '');
  const frame = document.createElement('iframe');
  frame.id = 'frame';
  frame.setAttribute('allow', 'fullscreen; autoplay; clipboard-write; camera; microphone');
  frame.setAttribute('sandbox', FRAME_SANDBOX);
  frame.referrerPolicy = 'no-referrer';
  frame.onload = () => { delete stage.dataset.pending; const m = $('.stage-bar .meta', stage); if (m) m.textContent = browser.name + ' · loaded'; };
  stage.appendChild(frame);
  frame.src = target;

  stage.dataset.pending = '1';
  const slow = setTimeout(() => {
    const m = $('.stage-bar .meta', stage);
    if (m && stage.dataset.pending) m.textContent = browser.name + ' · slow — try about:blank';
  }, 12000);

  railActions = {
    back: () => { goHash('#/browser'); },
    change: () => openBrowserPicker(browser.id),
    aboutblank: () => { clearTimeout(slow); openAboutBlank(target, browser.name); },
    mirror: () => { goHash('#/browse/' + browser.id + '?m=' + ((mirror + 1) % browser.urls.length)); },
    reload: () => renderBrowse(browser.id, q, ++state.token),
    fullscreen: () => toggleFullscreen(stage)
  };
}

function openBrowserPicker(currentId) {
  openModal({
    title: 'Change browser',
    body: `<p class="hint" style="margin-top:0">Pick the browser used for this session. The choice is saved as your default.</p>
      <div class="pick-list">
        ${allBrowsers().map((b) => `
          <button class="pick" data-pick="${esc(b.id)}" aria-pressed="${b.id === currentId}">
            <span style="min-width:0">
              <span class="p-name">${esc(b.name)}${b.custom ? ' \u00b7 yours' : ''}</span>
              <span class="p-desc" style="display:block">${esc(b.desc || b.urls[0] || '')}</span>
            </span>
            <span class="p-mark">${b.id === currentId ? 'ACTIVE' : 'SELECT'}</span>
          </button>`).join('')}
      </div>`,
    footer: `<button class="btn ghost" data-add-here>+ Add a browser</button>`,
    onMount: (wrap) => {
      $$('[data-pick]', wrap).forEach((btn) => {
        btn.onclick = () => {
          SETTINGS.browser = btn.dataset.pick;
          saveSettings();
          closeModal();
          goHash('#/browse/' + btn.dataset.pick);
          toast('BROWSER SWITCHED TO ' + btn.querySelector('.p-name').textContent.trim());
        };
      });
      const add = $('[data-add-here]', wrap);
      if (add) add.onclick = () => openBrowserEditor(null, (id) => openBrowserPicker(id));
    }
  });
}

function confirmRemoveBrowser(id) {
  const b = findBrowser(id);
  if (!b) return;
  openModal({
    title: 'Remove ' + b.name + '?',
    body: `<p class="hint" style="margin-top:0">This deletes the saved link from this browser. You can add it again any time.</p>
      <p class="hint" style="word-break:break-all">${esc(b.urls[0])}</p>`,
    footer: `<button class="btn ghost" data-close>Keep it</button><button class="btn primary" data-yes>Remove</button>`,
    onMount: (wrap) => { $('[data-yes]', wrap).onclick = () => { closeModal(); removeBrowser(id); }; }
  });
}

function openAboutBlank(url, name) {
  const win = window.open('about:blank', '_blank');
  if (!win) { toast('POPUP BLOCKED — ALLOW POPUPS', 'err'); return; }
  const doc = '<!doctype html><html><head><meta charset="utf-8"><title>' + esc(name) + '</title>' +
    '' +
    '</head><body><iframe src="' + esc(url) + '" allow="fullscreen; autoplay; clipboard-write; camera; microphone" referrerpolicy="no-referrer" sandbox="' + FRAME_SANDBOX + '"></iframe></body></html>';
  win.document.open();
  win.document.write(doc);
  win.document.close();
}

/* ================= background pixel field ================= */
let BG = null;
function syncBg() { if (BG) BG.sync(); }

function initBgField() {
  const canvas = document.getElementById('bg');
  if (!canvas || !canvas.getContext) return;
  const ctx = canvas.getContext('2d');
  const reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  let w = 0, h = 0, ink = '#ffffff', parts = [], raf = 0, running = false, last = 0;

  const readInk = () => {
    ink = getComputedStyle(document.documentElement).getPropertyValue('--ink').trim() || '#ffffff';
  };

  const makeParticle = (fromBottom) => ({
    x: Math.random() * w,
    y: fromBottom ? h + Math.random() * h * 0.3 : Math.random() * h,
    size: 3 + Math.floor(Math.random() * 4),
    speed: 9 + Math.random() * 24,
    drift: (Math.random() - 0.5) * 10,
    phase: Math.random() * Math.PI * 2,
    amp: 5 + Math.random() * 16,
    alpha: 0.07 + Math.random() * 0.15
  });

  const draw = (t, dt) => {
    ctx.clearRect(0, 0, w, h);
    ctx.fillStyle = ink;
    for (let i = 0; i < parts.length; i++) {
      const p = parts[i];
      if (dt) {
        p.y -= p.speed * dt;
        p.x += (p.drift + Math.sin(t * 0.7 + p.phase) * p.amp) * dt;
        if (p.y < -10) { parts[i] = makeParticle(true); continue; }
        if (p.x < -12) p.x = w + 12;
        if (p.x > w + 12) p.x = -12;
      }
      const rise = (h - p.y) / h;
      const fade = Math.min(1, rise / 0.14) * Math.min(1, (1 - rise) / 0.16);
      const twinkle = 0.75 + 0.25 * Math.sin(t * 1.7 + p.phase);
      ctx.globalAlpha = Math.max(0, p.alpha * fade * twinkle);
      ctx.fillRect(Math.round(p.x), Math.round(p.y), p.size, p.size);
    }
    ctx.globalAlpha = 1;
  };

  const frame = (now) => {
    const dt = Math.min(0.05, (now - last) / 1000 || 0);
    last = now;
    draw(now / 1000, dt);
    raf = requestAnimationFrame(frame);
  };

  const shouldRun = () => !reduce && SETTINGS.motion !== 'off' && !document.hidden &&
    !document.body.classList.contains('immersive');

  const sync = () => {
    if (shouldRun()) {
      if (!running) { running = true; last = performance.now(); raf = requestAnimationFrame(frame); }
      return;
    }
    if (running) {
      running = false;
      cancelAnimationFrame(raf);
      raf = 0;
    }
    draw(0, 0);
  };

  const resize = () => {
    w = window.innerWidth;
    h = window.innerHeight;
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    canvas.width = Math.round(w * dpr);
    canvas.height = Math.round(h * dpr);
    canvas.style.width = w + 'px';
    canvas.style.height = h + 'px';
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    const count = Math.max(30, Math.min(170, Math.round((w * h) / 15000)));
    parts = Array.from({ length: count }, () => makeParticle(false));
    draw(0, 0);
  };

  const recolor = () => { readInk(); if (!running) draw(0, 0); };

  BG = { sync, resize, recolor };
  readInk();
  resize();
  sync();

  let rt = 0;
  window.addEventListener('resize', () => {
    clearTimeout(rt);
    rt = setTimeout(() => { BG.resize(); sync(); }, 140);
  });
  document.addEventListener('visibilitychange', sync);
}

/* ================= boot ================= */
/* ---- house lettering: A becomes ₳, U becomes ⓤ ------------------------- */
// Text nodes only, so markup, attributes and typed input stay intact. The circled
// u is drawn with CSS because most Linux font stacks ship no glyph for U+24E4.
const FLUX_A = '\u20B3';
const FLUX_SKIP = new Set(['SCRIPT', 'STYLE', 'NOSCRIPT', 'TITLE', 'TEXTAREA', 'INPUT', 'SELECT', 'OPTION', 'CODE', 'PRE']);

function fluxWord(text) {
  const word = document.createElement('span');
  word.className = 'gl-word';
  let buf = '';
  for (const ch of text) {
    if (ch === 'a' || ch === 'A') { buf += FLUX_A; continue; }
    if (ch === 'u' || ch === 'U') {
      if (buf) { word.appendChild(document.createTextNode(buf)); buf = ''; }
      const ring = document.createElement('span');
      ring.className = 'gl-u';
      ring.textContent = 'u';
      word.appendChild(ring);
      continue;
    }
    buf += ch;
  }
  if (buf) word.appendChild(document.createTextNode(buf));
  return word;
}

function fluxRewrite(node) {
  const frag = document.createDocumentFragment();
  node.nodeValue.split(/(\s+)/).forEach((token) => {
    if (!token) return;
    if (!/[aAuU]/.test(token)) frag.appendChild(document.createTextNode(token));
    else frag.appendChild(fluxWord(token));
  });
  // A wrapper keeps the run a single flex item, so parents with a gap do not
  // split "Our" into "O" + ring + "r".
  const run = document.createElement('span');
  run.className = 'gl-run';
  run.appendChild(frag);
  node.parentNode.replaceChild(run, node);
}

function fluxText(root) {
  if (!root || root.nodeType !== 1) return;
  if (FLUX_SKIP.has(root.nodeName) || (root.closest && root.closest('[data-flux-off]'))) return;
  const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT, {
    acceptNode(node) {
      const parent = node.parentNode;
      if (!parent || FLUX_SKIP.has(parent.nodeName)) return NodeFilter.FILTER_REJECT;
      if (parent.closest && (parent.closest('.gl-u') || parent.closest('[data-flux-off]'))) return NodeFilter.FILTER_REJECT;
      return /[aAuU]/.test(node.nodeValue) ? NodeFilter.FILTER_ACCEPT : NodeFilter.FILTER_REJECT;
    }
  });
  const hits = [];
  while (walker.nextNode()) hits.push(walker.currentNode);
  hits.forEach(fluxRewrite);
}

function initFluxPlaceholders() {
  $$('.search-wrap input[placeholder], .search-form input[placeholder]').forEach((input) => {
    const text = input.placeholder;
    if (!text || input.dataset.phDone) return;
    input.dataset.phDone = '1';
    if (!/[aAuU]/.test(text)) return;
    if (!input.getAttribute('aria-label')) input.setAttribute('aria-label', text);
    input.setAttribute('placeholder', ' ');
    const src = document.createElement('span');
    src.textContent = text;
    fluxText(src);
    const ph = document.createElement('span');
    ph.className = 'flux-ph';
    ph.dataset.fluxOff = '';
    ph.setAttribute('aria-hidden', 'true');
    ph.innerHTML = src.innerHTML;
    (input.parentElement || input).appendChild(ph);
    const sync = () => { ph.classList.toggle('off', !!input.value); };
    ['input', 'change', 'focus', 'blur', 'keyup'].forEach((ev) => input.addEventListener(ev, sync));
    sync();
  });
}

function initLettering() {
  const dirty = new Set();
  let queued = false;
  const flush = () => {
    queued = false;
    dirty.forEach((el) => { if (el && el.isConnected) fluxText(el); });
    dirty.clear();
    initFluxPlaceholders();
    cloakTitles();
  };
  new MutationObserver((records) => {
    records.forEach((rec) => {
      if (rec.type === 'characterData') { if (rec.target.parentNode) dirty.add(rec.target.parentNode); return; }
      rec.addedNodes.forEach((node) => {
        if (node.nodeType === 1) dirty.add(node);
        else if (node.nodeType === 3 && node.parentNode) dirty.add(node.parentNode);
      });
    });
    if (queued || !dirty.size) return;
    queued = true;
    requestAnimationFrame(flush);
  }).observe(document.documentElement, { childList: true, subtree: true, characterData: true });
  fluxText(document.body);
  fluxText(document.head);
  initFluxPlaceholders();
}

/* ---- launch screen: run the site at about:blank or as a blob: ------------ */
function launchDoc(mode) {
  // a launched tab has no hash of its own, so the page it should open rides along
  const mark = '<script>window.__FLUX_LAUNCHED=' + JSON.stringify(mode) +
    ';window.__FLUX_ROUTE=' + JSON.stringify(currentHash() || '') + ';<\/script>';
  // about:blank and blob: documents have no base url, so the stylesheet, script
  // and artwork have to be pinned to the page that spawned them
  const base = '<base href="' + location.href.replace(/[#?].*$/, '') + '">';
  return LAUNCH_SRC.replace(/<head([^>]*)>/i, (m) => m + base + mark);
}

function stayHere() {
  const box = $('#launch');
  if (box) box.hidden = true;
  document.body.classList.remove('launching');
}

function launchInto(mode) {
  const note = $('#launchNote');
  const doc = launchDoc(mode);
  let win = null;
  try {
    if (mode === 'blob') {
      win = window.open(URL.createObjectURL(new Blob([doc], { type: 'text/html' })), '_blank');
    } else {
      win = window.open('about:blank', '_blank');
      if (win) { win.document.open(); win.document.write(doc); win.document.close(); }
    }
  } catch (err) { win = null; }
  if (!win) {
    if (note) note.innerHTML = 'popup blocked \u2014 <a data-stay>stay in this tab</a> instead';
    const stay = note && note.querySelector('[data-stay]');
    if (stay) stay.onclick = stayHere;
    return;
  }
  if (note) note.textContent = (mode === 'blob' ? 'opened as a blob tab' : 'opened at about:blank') + ' \u2014 this one can be closed';
}

function initLaunch() {
  const box = $('#launch');
  if (!box) return;
  if (window.__FLUX_LAUNCHED) { box.remove(); return; }
  // a tab opened by "open in new tab" is already the detached view; gating it
  // would ask for a launch mode and then open yet another tab
  if (parseRoute().q.get('detached') === '1') { box.remove(); document.body.classList.remove('launching'); return; }
  box.hidden = false;
  document.body.classList.add('launching');
  $$('[data-launch]', box).forEach((btn) => { btn.onclick = () => launchInto(btn.dataset.launch); });
  window.addEventListener('keydown', (e) => { if (e.key === 'Escape' && !box.hidden) { e.preventDefault(); stayHere(); } });
}

function boot() {
  renderXmasScene();
  applySettings();
  initBgField();
  initLettering();
  initBgParallax();
  initCardTilt();
  musBoot();
  renderDock();
  initLaunch();
  const last = SETTINGS.remember ? store.get('last', null) : null;
  const target = (last && last.hash) || '#/' + (SETTINGS.landing || 'home');
  if (window.__FLUX_LAUNCHED) LAUNCH_ROUTE = window.__FLUX_ROUTE || target;
  else if (!location.hash) location.replace(target);
  render();
}
window.addEventListener('hashchange', render);
window.addEventListener('pagehide', () => {
  if (!SETTINGS.clearExit) return;
  try {
    localStorage.setItem(PREFIX + 'pendingWipe', '1');
    sessionStorage.setItem(PREFIX + 'exiting', '1');
  } catch (e) {}
});
window.addEventListener('keydown', (e) => {
  if (panicOn) {
    if (panicHotkey(e)) { e.preventDefault(); setPanic(false); }
    return;
  }
  if (SETTINGS.panic && panicHotkey(e)) { e.preventDefault(); setPanic(true); return; }
  if (e.key === 'Escape') { closeModal(); if (document.fullscreenElement) document.exitFullscreen().catch(() => {}); }
  if (e.target.matches('input, textarea, select') || document.querySelector('.modal-backdrop')) return;
  if (musOnPage()) {
    if (e.key === ' ' || e.code === 'Space') { e.preventDefault(); musToggle(); }
    else if (e.key === 'ArrowLeft') { e.preventDefault(); musSeekBy(-5); }
    else if (e.key === 'ArrowRight') { e.preventDefault(); musSeekBy(5); }
    else if (e.key === 'n') { e.preventDefault(); musNext(false); }
    else if (e.key === 'p') { e.preventDefault(); musPrev(); }
    else if (e.key === 'm') { e.preventDefault(); musSetMuted(!MUSIC.muted); }
  }
});
boot();


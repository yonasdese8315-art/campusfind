import fs from 'node:fs/promises';
import path from 'node:path';
import { pathToFileURL } from 'node:url';

const artifactToolPath = 'C:\\Program Files\\WindowsApps\\OpenAI.CodexPrimaryRuntime.v26-1123-915-0_26.1123.915.0_x64__3k8sg7r9htsxt\\dependencies\\node\\node_modules\\@oai\\artifact-tool\\dist\\artifact_tool.mjs';
const { Presentation, PresentationFile } = await import(pathToFileURL(artifactToolPath).href);

const root = 'C:/Users/H/campusfind';
const buildDir = path.join(root, '.codex-presentation-build');
const outDir = path.join(root, 'presentations');
const navy = '#062D5C';
const blue = '#0A468C';
const sky = '#1672C6';
const gold = '#F5BC1C';
const paper = '#F1F5FB';
const ink = '#0F2744';
const muted = '#526A84';
const white = '#FFFFFF';
const font = 'Arial';

const presentation = Presentation.create({ slideSize: { width: 1280, height: 720 } });

function shape(slide, name, geometry, position, fill = 'none', lineFill = 'none', lineWidth = 0) {
  return slide.shapes.add({
    geometry,
    name,
    position,
    fill,
    line: { style: 'solid', fill: lineFill, width: lineWidth },
  });
}

function text(slide, name, value, position, style = {}) {
  const box = shape(slide, name, 'textbox', position, 'none');
  box.text = value;
  box.text.style = {
    typeface: font,
    fontSize: '18pt',
    color: ink,
    verticalAlignment: 'middle',
    alignment: 'left',
    wrap: 'square',
    autoFit: 'shrinkText',
    insets: 0,
    ...style,
  };
  return box;
}

async function addImage(slide, name, imagePath, position, fit = 'cover') {
  const bytes = await fs.readFile(imagePath);
  const blob = bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength);
  const contentType = imagePath.toLowerCase().endsWith('.png') ? 'image/png' : 'image/jpeg';
  return slide.images.add({ blob, contentType, alt: name, position, fit });
}

function addFooter(slide, slideNumber, light = false) {
  const fg = light ? '#C8D7E8' : muted;
  shape(slide, `footer-rule-${slideNumber}`, 'rect', { left: 64, top: 676, width: 1152, height: 1 }, light ? '#416082' : '#D8E2EF');
  text(slide, `footer-label-${slideNumber}`, 'CAMPUSFIND  /  ADVANCED PROGRAMMING', { left: 66, top: 684, width: 520, height: 20 }, { fontSize: '8pt', bold: true, color: fg });
  text(slide, `footer-number-${slideNumber}`, String(slideNumber).padStart(2, '0'), { left: 1170, top: 682, width: 44, height: 22 }, { fontSize: '10pt', bold: true, color: fg, alignment: 'right' });
}

function addTitle(slide, titleText, number) {
  shape(slide, `title-accent-${number}`, 'rect', { left: 66, top: 56, width: 7, height: 48 }, gold);
  text(slide, `slide-title-${number}`, titleText, { left: 92, top: 52, width: 1110, height: 64 }, { fontSize: '34pt', bold: true, color: navy });
}

function addBullets(slide, bullets, { left = 82, top = 164, width = 690, rowHeight = 78, fontSize = '20pt', color = ink } = {}) {
  bullets.forEach((item, i) => {
    const y = top + i * rowHeight;
    shape(slide, `bullet-${i}-${top}`, 'ellipse', { left, top: y + 16, width: 11, height: 11 }, gold);
    text(slide, `bullet-text-${i}-${top}`, item, { left: left + 28, top: y, width, height: rowHeight - 8 }, { fontSize, color, verticalAlignment: 'top' });
  });
}

function addNode(slide, name, label, x, y, w, h, { fill = white, color = navy, border = '#B8CBE0', fontSize = '17pt' } = {}) {
  const box = shape(slide, name, 'roundRect', { left: x, top: y, width: w, height: h }, fill, border, 1.5);
  box.text = label;
  box.text.style = {
    typeface: font,
    fontSize,
    bold: true,
    color,
    alignment: 'center',
    verticalAlignment: 'middle',
    wrap: 'square',
    autoFit: 'shrinkText',
    insets: { top: 8, right: 12, bottom: 8, left: 12 },
  };
  return box;
}

function arrow(slide, name, x1, y1, x2, y2, color = sky) {
  return slide.shapes.add({
    geometry: 'connector',
    kind: 'straight',
    position: { left: x1, top: y1, width: x2 - x1, height: y2 - y1 },
    line: { style: 'solid', fill: color, width: 2 },
    tail: { type: 'triangle', width: 'sm', length: 'sm' },
  });
}

function setNotes(slide, script) {
  slide.speakerNotes.text = script;
  slide.speakerNotes.setVisible(true);
}

// 1 — Title
{
  const slide = presentation.slides.add();
  slide.background.fill = navy;
  await addImage(slide, 'Bahir Dar University campus beside Lake Tana', `${root}/frontend/public/images/bdu-campus-hero.jpg`, { left: 535, top: 0, width: 745, height: 720 }, 'cover');
  shape(slide, 'cover-left-panel', 'rect', { left: 0, top: 0, width: 590, height: 720 }, navy);
  shape(slide, 'cover-gold-line', 'rect', { left: 0, top: 0, width: 590, height: 9 }, gold);
  await addImage(slide, 'Bahir Dar University seal', `${root}/frontend/public/bdu-poly-logo.png`, { left: 66, top: 62, width: 80, height: 80 }, 'contain');
  text(slide, 'cover-institution', 'BAHIR DAR UNIVERSITY', { left: 166, top: 79, width: 340, height: 24 }, { fontSize: '10pt', bold: true, color: '#D8E6F5' });
  text(slide, 'cover-title', 'CampusFind', { left: 64, top: 215, width: 480, height: 76 }, { fontSize: '50pt', bold: true, color: white });
  text(slide, 'cover-subtitle', 'University Lost & Found\nManagement System', { left: 68, top: 301, width: 430, height: 103 }, { fontSize: '27pt', bold: true, color: '#EAF2FC', verticalAlignment: 'top' });
  shape(slide, 'cover-short-rule', 'rect', { left: 68, top: 429, width: 74, height: 5 }, gold);
  addBullets(slide, ['Advanced Programming — final presentation', '4th-year Computer Engineering', 'Bahir Dar University'], { left: 68, top: 468, width: 455, rowHeight: 44, fontSize: '14pt', color: '#EAF2FC' });
  text(slide, 'cover-time', '5 MINUTES  ·  8 SLIDES', { left: 68, top: 640, width: 360, height: 24 }, { fontSize: '9pt', bold: true, color: '#C8D7E8' });
  setNotes(slide, 'About 20 seconds. Good morning. I am presenting CampusFind, a university lost-and-found system for Bahir Dar University. I will briefly explain the problem, how the system is organized, how it protects claims, and then walk through the main return workflow.');
}

// 2 — Problem
{
  const slide = presentation.slides.add();
  slide.background.fill = white;
  addTitle(slide, 'The lost-property problem', 2);
  addBullets(slide, [
    'Reports are scattered across people and informal channels.',
    'Finders, claimants and officers need one shared case record.',
    'A possible match is not proof of ownership.',
    'The physical return needs a clear, recorded handover.',
  ], { width: 650, rowHeight: 93, fontSize: '20pt' });
  await addImage(slide, 'Bahir Dar University campus entrance', `${root}/frontend/public/images/bdu-campus-gate.jpg`, { left: 800, top: 175, width: 405, height: 365 }, 'cover');
  shape(slide, 'problem-photo-accent', 'rect', { left: 800, top: 540, width: 405, height: 8 }, gold);
  text(slide, 'problem-caption', 'ONE CASE RECORD  ·  CLEAR RESPONSIBILITY', { left: 800, top: 562, width: 405, height: 26 }, { fontSize: '9pt', bold: true, color: blue, alignment: 'center' });
  addFooter(slide, 2);
  setNotes(slide, 'About 35 seconds. At a university, a lost item may be reported to different people and places. A finder is not automatically the owner, and a similar description does not prove a claim. CampusFind gives the claimant, finder and authorized staff a shared case process, including a separate record when the item is physically returned.');
}

// 3 — Solution
{
  const slide = presentation.slides.add();
  slide.background.fill = paper;
  addTitle(slide, 'One workflow from report to return', 3);
  addBullets(slide, [
    'Report a lost or found item with details, date, location and photo.',
    'Matching suggests possible lost–found pairs for people to review.',
    'A claimant submits private evidence for an officer to verify.',
    'A separate handover record confirms the item was returned.',
  ], { width: 740, rowHeight: 84, fontSize: '19pt' });
  await addImage(slide, 'Bahir Dar University campus courtyard', `${root}/frontend/public/images/bdu-courtyard.jpg`, { left: 884, top: 194, width: 316, height: 245 }, 'cover');
  text(slide, 'solution-image-caption', 'REPORT  →  MATCH  →  VERIFY  →  RETURN', { left: 884, top: 454, width: 316, height: 28 }, { fontSize: '9pt', bold: true, color: blue, alignment: 'center' });
  shape(slide, 'solution-callout-rule', 'rect', { left: 884, top: 509, width: 5, height: 88 }, gold);
  text(slide, 'solution-callout', 'A match helps people search.\nAn officer decides the claim.', { left: 907, top: 512, width: 294, height: 80 }, { fontSize: '17pt', bold: true, color: navy, verticalAlignment: 'top' });
  addFooter(slide, 3);
  setNotes(slide, 'About 35 seconds. Users can submit either type of report, and one person may report both lost and found items. The matching service ranks possible pairs using item information, category, location and date. It only suggests candidates. A claimant must still submit ownership evidence, and an officer reviews it. Approval is separate from the physical handover.');
}

// 4 — Architecture
{
  const slide = presentation.slides.add();
  slide.background.fill = white;
  addTitle(slide, 'Application architecture', 4);
  text(slide, 'architecture-caption', 'A request moves through clear layers before database access.', { left: 82, top: 137, width: 900, height: 30 }, { fontSize: '15pt', color: muted });
  const y = 260;
  const nodes = [
    addNode(slide, 'arch-vue', 'Vue 3\nViews · Router · Stores', 62, y, 188, 100, { fill: paper, fontSize: '15pt' }),
    addNode(slide, 'arch-api', 'REST API\nControllers · DTOs', 293, y, 188, 100, { fill: '#EAF2FC', fontSize: '15pt' }),
    addNode(slide, 'arch-service', 'Services\nBusiness rules', 524, y, 188, 100, { fill: '#EAF2FC', fontSize: '15pt' }),
    addNode(slide, 'arch-repository', 'Repositories\nSpring Data JPA', 755, y, 188, 100, { fill: '#EAF2FC', fontSize: '15pt' }),
    addNode(slide, 'arch-db', 'SQL Server\nRelational database', 986, y, 220, 100, { fill: navy, color: white, border: navy, fontSize: '15pt' }),
  ];
  arrow(slide, 'arch-arrow-1', 251, y + 50, 287, y + 50);
  arrow(slide, 'arch-arrow-2', 482, y + 50, 518, y + 50);
  arrow(slide, 'arch-arrow-3', 713, y + 50, 749, y + 50);
  arrow(slide, 'arch-arrow-4', 944, y + 50, 980, y + 50);
  shape(slide, 'security-bar', 'roundRect', { left: 293, top: 190, width: 650, height: 42 }, navy, navy, 1);
  text(slide, 'security-bar-text', 'Spring Security  ·  JWT authentication  ·  Role checks', { left: 308, top: 194, width: 620, height: 32 }, { fontSize: '13pt', bold: true, color: white, alignment: 'center' });
  addBullets(slide, [
    'Packages are grouped by feature, not by one global controller folder.',
    'Services hold the rules; repositories handle database access.',
    'DTOs define what enters and leaves the API.',
  ], { left: 100, top: 425, width: 1070, rowHeight: 57, fontSize: '16pt' });
  addFooter(slide, 4);
  setNotes(slide, 'About 40 seconds. The frontend uses Vue views and the router, with stores and an API service layer. It calls a REST API. The Java backend is organized by feature, such as item, claim, handover and notification. Controllers accept requests, services apply business rules, and repositories use Spring Data JPA to work with SQL Server. Spring Security checks the JWT and roles before protected actions.');
}

// 5 — Database
{
  const slide = presentation.slides.add();
  slide.background.fill = paper;
  addTitle(slide, 'Database design: core relationships', 5);
  const top = 205;
  addNode(slide, 'er-users', 'USERS\nreporter · claimant', 66, top, 205, 72, { fill: navy, color: white, border: navy, fontSize: '13pt' });
  addNode(slide, 'er-reports', 'ITEM_REPORTS', 368, top, 220, 72, { fill: navy, color: white, border: navy });
  addNode(slide, 'er-claims', 'CLAIMS', 690, top, 190, 72, { fill: navy, color: white, border: navy });
  addNode(slide, 'er-evidence', 'CLAIM_EVIDENCE', 986, top, 220, 72, { fill: navy, color: white, border: navy, fontSize: '15pt' });
  arrow(slide, 'er-user-report', 273, top + 36, 362, top + 36);
  arrow(slide, 'er-report-claim', 590, top + 36, 684, top + 36);
  arrow(slide, 'er-claim-evidence', 882, top + 36, 980, top + 36);
  text(slide, 'er-user-report-label', 'reports', { left: 289, top: top + 7, width: 70, height: 23 }, { fontSize: '9pt', bold: true, color: blue, alignment: 'center' });
  text(slide, 'er-report-claim-label', 'claimed through', { left: 591, top: top + 7, width: 94, height: 23 }, { fontSize: '8pt', bold: true, color: blue, alignment: 'center' });
  text(slide, 'er-evidence-label', 'supports claim', { left: 884, top: top + 7, width: 94, height: 23 }, { fontSize: '8pt', bold: true, color: blue, alignment: 'center' });
  addNode(slide, 'er-roles', 'USER_ROLES  ·  ROLES', 66, 352, 205, 70, { fill: white, fontSize: '13pt' });
  addNode(slide, 'er-matches', 'ITEM_MATCHES', 368, 352, 220, 70, { fill: white, fontSize: '14pt' });
  addNode(slide, 'er-handovers', 'ITEM_HANDOVERS', 690, 352, 220, 70, { fill: white, fontSize: '14pt' });
  arrow(slide, 'er-user-roles', 168, 281, 168, 345);
  arrow(slide, 'er-report-match', 478, 281, 478, 345);
  arrow(slide, 'er-claim-handover', 785, 281, 785, 345);
  text(slide, 'er-user-roles-label', 'role link', { left: 177, top: 302, width: 78, height: 20 }, { fontSize: '8pt', color: blue });
  addBullets(slide, [
    'Reports link the person who submitted them to category and location.',
    'Claims and private evidence are separate from item reports.',
    'Handover is recorded separately from claim approval.',
  ], { left: 92, top: 462, width: 1080, rowHeight: 55, fontSize: '15pt' });
  text(slide, 'er-supporting-tables', 'Supporting records: images · status history · notifications · conversations · audit logs', { left: 95, top: 631, width: 1090, height: 24 }, { fontSize: '9pt', color: muted, alignment: 'center' });
  addFooter(slide, 5);
  setNotes(slide, 'About 40 seconds. The database keeps the main concepts separate. Users can have roles through a join table. An item report belongs to its reporter and can relate to claims. Ownership evidence is private and stored against a claim. A handover is its own record, so approving a claim does not falsely imply the item has already been returned. Other tables support images, matches, messages, notifications and audit history.');
}

// 6 — Security
{
  const slide = presentation.slides.add();
  slide.background.fill = white;
  addTitle(slide, 'Security: JWT, roles and privacy', 6);
  const y = 205;
  addNode(slide, 'sec-login', 'Login', 80, y, 180, 78, { fill: paper });
  addNode(slide, 'sec-jwt', 'Signed JWT\nidentity · role · expiry', 360, y, 220, 78, { fill: '#EAF2FC', fontSize: '14pt' });
  addNode(slide, 'sec-bearer', 'Bearer token\non API request', 680, y, 210, 78, { fill: '#EAF2FC', fontSize: '14pt' });
  addNode(slide, 'sec-check', 'Verify token\ncheck permission', 990, y, 220, 78, { fill: navy, color: white, border: navy, fontSize: '14pt' });
  arrow(slide, 'sec-arrow1', 262, y + 39, 354, y + 39);
  arrow(slide, 'sec-arrow2', 582, y + 39, 674, y + 39);
  arrow(slide, 'sec-arrow3', 892, y + 39, 984, y + 39);
  text(slide, 'sec-roles-title', 'ROLE BOUNDARIES', { left: 84, top: 337, width: 1100, height: 30 }, { fontSize: '14pt', bold: true, color: blue, alignment: 'center' });
  text(slide, 'sec-roles', 'USER  ·  report, search and claim       OFFICER  ·  review and hand over       ADMIN  ·  manage users and system settings', { left: 100, top: 375, width: 1080, height: 55 }, { fontSize: '15pt', bold: true, color: navy, alignment: 'center' });
  addBullets(slide, [
    'Passwords are stored as BCrypt hashes, not plain text.',
    'Protected APIs check token signature, expiry and role.',
    'Public item DTOs hide private verification details.',
    'Only authorized staff can review evidence and record returns.',
  ], { left: 125, top: 457, width: 1020, rowHeight: 47, fontSize: '14pt' });
  addFooter(slide, 6);
  setNotes(slide, 'About 35 seconds. A user logs in and receives a signed JWT. The frontend sends it as a bearer token to protected API routes. The backend verifies the signature and expiration, then checks the user role for the action. Passwords are stored as BCrypt hashes. Public item responses do not expose private claim evidence or other verification details.');
}

// 7 — Demo
{
  const slide = presentation.slides.add();
  slide.background.fill = paper;
  addTitle(slide, 'Live demo: from lost report to handover', 7);
  addBullets(slide, [
    'USER files a LOST report and checks its status.',
    'OFFICER reviews a FOUND report and records it as approved.',
    'Matching suggests the pair; the claimant submits ownership evidence.',
    'OFFICER reviews the claim, then records a separate verified handover.',
  ], { left: 84, top: 155, width: 790, rowHeight: 91, fontSize: '18pt' });
  await addImage(slide, 'Bahir Dar University main library', `${root}/frontend/public/images/bdu-library.jpg`, { left: 930, top: 182, width: 270, height: 192 }, 'cover');
  addNode(slide, 'demo-step-review', 'Review evidence\nrequest more info or decide', 910, 412, 300, 78, { fill: white, fontSize: '13pt' });
  addNode(slide, 'demo-step-handover', 'Verify identity\nrecord returned item', 910, 520, 300, 78, { fill: navy, color: white, border: navy, fontSize: '13pt' });
  arrow(slide, 'demo-arrow', 1060, 495, 1060, 514);
  text(slide, 'demo-caution', 'Use test accounts and a sample item. Do not show real private evidence.', { left: 82, top: 603, width: 790, height: 32 }, { fontSize: '11pt', bold: true, color: blue });
  addFooter(slide, 7);
  setNotes(slide, 'About 60 seconds. For the demo, sign in as a regular user and create a lost report. Switch to an officer account to review a found report and approve it. Show the suggested match, then return to the claimant account and submit a claim with sample evidence. The officer reviews the evidence and can request more information or decide. Finally, record and verify the physical handover. Use test data only.');
}

// 8 — Tests, challenges and next steps
{
  const slide = presentation.slides.add();
  slide.background.fill = white;
  addTitle(slide, 'Testing, challenges and next steps', 8);
  addBullets(slide, [
    '21 JUnit test classes cover services, controllers and security.',
    'Hard parts: privacy, competing claims and separate custody states.',
    'Improve match ranking with feedback and more useful item signals.',
    'Next: deploy with monitoring and add optional email or SMS alerts.',
  ], { left: 91, top: 177, width: 780, rowHeight: 84, fontSize: '19pt' });
  shape(slide, 'takeaway-bar', 'rect', { left: 930, top: 195, width: 265, height: 340 }, navy);
  text(slide, 'takeaway-kicker', 'KEY POINT', { left: 958, top: 228, width: 210, height: 25 }, { fontSize: '10pt', bold: true, color: gold });
  text(slide, 'takeaway-text', 'A suggested match is not proof.\n\nA claim approval is not a handover.', { left: 958, top: 272, width: 208, height: 190 }, { fontSize: '22pt', bold: true, color: white, verticalAlignment: 'top' });
  text(slide, 'takeaway-footer', 'Verify first. Record the return.', { left: 958, top: 481, width: 208, height: 31 }, { fontSize: '12pt', color: '#D5E3F2' });
  addFooter(slide, 8);
  setNotes(slide, 'About 35 seconds. The repository contains 21 JUnit test classes covering service behavior, controllers and security. Important design challenges include protecting ownership evidence, handling competing claims safely, and keeping claim approval separate from physical custody. Next, I would improve match ranking using feedback, add optional external notifications, and prepare monitoring for deployment. Thank you; I am ready for your questions.');
}

await fs.mkdir(buildDir, { recursive: true });
await fs.mkdir(outDir, { recursive: true });

for (const [index, slide] of presentation.slides.items.entries()) {
  const png = await presentation.export({ slide, format: 'png', scale: 1 });
  await fs.writeFile(path.join(buildDir, `slide-${String(index + 1).padStart(2, '0')}.png`), new Uint8Array(await png.arrayBuffer()));
}
const montage = await presentation.export({ format: 'png', montage: true });
await fs.writeFile(path.join(buildDir, 'montage.png'), new Uint8Array(await montage.arrayBuffer()));
const pptx = await PresentationFile.exportPptx(presentation);
await pptx.save(path.join(buildDir, 'CampusFind_Final_Presentation.candidate.pptx'));
console.log(`Exported ${presentation.slides.items.length} slides to ${buildDir}`);

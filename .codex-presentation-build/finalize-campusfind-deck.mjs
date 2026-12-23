import path from 'node:path';
import { pathToFileURL } from 'node:url';

const workspaceDir = 'C:/Users/H/campusfind';
const skillDir = 'C:/Users/H/.codex/plugins/cache/openai-primary-runtime/presentations/26.1123.11515/skills/presentations';
const candidatePath = path.join(workspaceDir, '.codex-presentation-build', 'CampusFind_Final_Presentation.candidate.pptx');
const finalPath = path.join(workspaceDir, 'presentations', 'CampusFind_Final_Presentation.pptx');
const { finalizePresentation } = await import(pathToFileURL(path.join(skillDir, 'container_tools/artifact_tool_utils.mjs')).href);

const result = await finalizePresentation({
  explicitTotalSlideCount: 8,
  requiredNativeTableOwnerSlides: [],
  requiredNativeChartOwnerSlides: [],
  workspaceDir,
  candidatePath,
  finalPath,
  pythonExecutable: 'C:/Program Files/WindowsApps/OpenAI.CodexPrimaryRuntime.v26-1123-915-0_26.1123.915.0_x64__3k8sg7r9htsxt/dependencies/python/python.exe',
  integrityValidatorPath: path.join(skillDir, 'container_tools/inspect_presentation_package_integrity.py'),
  layoutValidatorPath: path.join(skillDir, 'container_tools/inspect_presentation_layout_geometry.py'),
  layoutArgs: [
    '--expected-slide-size-emu', '12192000,6858000',
    '--validate-bullet-geometry',
    '--validate-heading-fit',
  ],
  fontPolicy: { basis: 'design', families: ['Arial'] },
  verifyArtifactToolImport: true,
  receiptPath: path.join(workspaceDir, '.codex-presentation-build', 'CampusFind_Final_Presentation.validation.json'),
});
console.log(JSON.stringify(result, null, 2));

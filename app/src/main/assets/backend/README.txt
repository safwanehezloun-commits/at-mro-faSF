FormStudio - Google Apps Script Backend Kit (Engine v3.0.0 / Manifest v3)
=========================================================================

Files in this ZIP (UTF-8 without BOM, LF line endings):
1. Code.gs         - Pure ASCII server logic
2. Index.html      - Public form UI (file name in Apps Script must be "Index" with capital I)
3. appsscript.json - Apps Script manifest (enable "Show appsscript.json manifest file in editor")
4. README.txt      - Setup instructions

Exact Setup Steps:
1. Open https://script.google.com and create a new project.
2. In Project Settings:
   - Enable "Show appsscript.json manifest file in editor".
   - Under Script Properties, add key: ADMIN_TOKEN
     with a strong random value (keep it private; enter the same value in FormStudio app Settings).
3. Replace each file carefully:
   - Open Code.gs -> SELECT ALL and DELETE ALL existing content -> paste Code.gs from this ZIP.
   - Click + -> HTML -> name it EXACTLY: Index (capital I; Apps Script adds .html)
     -> SELECT ALL and DELETE ALL existing content -> paste Index.html from this ZIP.
   - Open appsscript.json -> SELECT ALL and DELETE ALL existing content -> paste appsscript.json from this ZIP.
   - Click Save.
4. From the top toolbar function dropdown, select setupProject (NOT doGet) and click Run.
   - Approve Google Drive and Google Sheets permissions when prompted.
   - ROOT_FOLDER_ID and REGISTRY_SHEET_ID are created automatically and saved in Script Properties.
5. Deploy -> New deployment -> Select type: Web app
   - Execute as: Me (USER_DEPLOYING)
   - Who has access: Anyone (ANYONE_ANONYMOUS)
   - Copy the generated /exec URL.
6. In FormStudio app -> Settings:
   - Paste the /exec URL and ADMIN_TOKEN.
   - Tap Test Connection to verify connectivity and matching ENGINE_VERSION (3.0.0).

Updating an Existing Deployment:
- Replace Code.gs and Index.html (delete all before pasting), save, then:
  Deploy -> Manage deployments -> Edit (pencil icon) -> Version: New version -> Deploy.

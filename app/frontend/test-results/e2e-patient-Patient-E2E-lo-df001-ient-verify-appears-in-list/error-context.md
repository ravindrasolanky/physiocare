# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: e2e-patient.spec.ts >> Patient E2E >> login, add patient, verify appears in list
- Location: e2e-patient.spec.ts:5:3

# Error details

```
TimeoutError: page.waitForSelector: Timeout 10000ms exceeded.
Call log:
  - waiting for locator('a[href="/patients/new"]') to be visible

```

# Page snapshot

```yaml
- generic [ref=e2]:
  - generic [ref=e3]:
    - complementary [ref=e4]:
      - generic [ref=e5]:
        - generic [ref=e6]: PhysioCare
        - navigation "Main navigation" [ref=e8]:
          - link "Dashboard" [ref=e9] [cursor=pointer]:
            - /url: /dashboard
          - link "Patients" [active] [ref=e12] [cursor=pointer]:
            - /url: ""
          - link "Appointments" [ref=e15] [cursor=pointer]:
            - /url: /appointments
          - link "Billing" [ref=e18] [cursor=pointer]:
            - /url: /billing
          - link "Exercises" [ref=e21] [cursor=pointer]:
            - /url: /exercises
          - link "Equipment" [ref=e24] [cursor=pointer]:
            - /url: /equipment
          - link "Settings" [ref=e28] [cursor=pointer]:
            - /url: /settings
        - paragraph [ref=e33]: PhysioCare v1.0.0
    - generic [ref=e34]:
      - banner [ref=e35]:
        - generic [ref=e36]:
          - generic:
            - heading [level=1]
          - generic [ref=e37]:
            - generic [ref=e38]: Administrator
            - button "A admin" [ref=e40] [cursor=pointer]:
              - generic [ref=e41]: A
              - generic [ref=e43]: admin
      - main [ref=e46]:
        - generic [ref=e47]:
          - generic [ref=e49]:
            - heading "Patients" [level=1] [ref=e50]
            - paragraph [ref=e51]: Manage patient records and medical history
          - generic [ref=e54]:
            - paragraph [ref=e55]: "Failed to load patients: Request failed with status code 500"
            - button "Retry" [ref=e56] [cursor=pointer]
  - button "Open Tanstack query devtools" [ref=e107] [cursor=pointer]
```

# Test source

```ts
  1  | import { test, expect } from '@playwright/test'
  2  | 
  3  | test.describe('Patient E2E', () => {
  4  |   test.setTimeout(120000)
  5  |   test('login, add patient, verify appears in list', async ({ page }) => {
  6  |     // 1. Go to login page
  7  |     await page.goto('http://localhost:5174/login')
  8  | 
  9  |     // 2. Fill login form
  10 |     await page.fill('input[name="username"]', 'admin')
  11 |     await page.fill('input[name="password"]', 'admin123')
  12 |     await page.click('button[type="submit"]')
  13 | 
  14 |     // 3. Wait for redirect to dashboard
  15 |     await page.waitForURL('**/dashboard')
  16 |     await expect(page.locator('h1.page-title')).toContainText('Dashboard')
  17 | 
  18 |     // 4. Navigate to patients page via sidebar
  19 |     await page.click('a[href="/patients"]')
  20 |     await page.waitForURL('**/patients')
  21 |     await expect(page.locator('h1.page-title')).toContainText('Patients')
  22 | 
  23 |     // 5. Click New Patient button (wait for loading to complete first)
  24 |     // First wait for network to be idle (patient list API call)
  25 |     await page.waitForLoadState('networkidle')
  26 |     // Wait for the table to appear (indicates data loaded) OR the New Patient button
  27 |     await page.waitForSelector('table, a[href="/patients/new"], .card:has-text("Failed to load"), .card:has-text("No patients found")', { state: 'visible', timeout: 30000 })
  28 |     // Debug: take screenshot
  29 |     await page.screenshot({ path: 'test-results/patients-page-loaded.png', fullPage: true })
  30 |     // Check what's on the page
  31 |     const pageContent = await page.content()
  32 |     console.log('Page content preview:', pageContent.substring(0, 5000))
  33 |     // Check if sidebar exists
  34 |     const sidebarContent = await page.locator('aside, .sidebar, nav').first().textContent().catch(() => 'NO SIDEBAR')
  35 |     console.log('Sidebar content:', sidebarContent)
  36 |     // Check if we're on the right page
  37 |     const h1Content = await page.locator('h1.page-title').first().textContent().catch(() => 'NO H1')
  38 |     console.log('Page title:', h1Content)
  39 |     // Check the entire page content for New Patient button
  40 |     const fullContent = await page.content()
  41 |     const hasNewPatient = fullContent.includes('New Patient')
  42 |     const hasPatientsNew = fullContent.includes('/patients/new')
  43 |     console.log('Has "New Patient" text:', hasNewPatient)
  44 |     console.log('Has "/patients/new" href:', hasPatientsNew)
  45 |     // Check user permissions in localStorage
  46 |     const localStorageContent = await page.evaluate(() => JSON.stringify(localStorage))
  47 |     console.log('localStorage:', localStorageContent)
  48 |     // Check for loading spinner
  49 |     const loadingSpinner = await page.locator('.animate-spin').count()
  50 |     console.log('Loading spinners:', loadingSpinner)
  51 |     // Check for error message
  52 |     const errorMessage = await page.locator('.bg-red-50, .text-red-700').count()
  53 |     console.log('Error elements:', errorMessage)
  54 |     if (errorMessage > 0) {
  55 |       const errorText = await page.locator('.bg-red-50, .text-red-700').first().textContent()
  56 |       console.log('Error text:', errorText)
  57 |     }
  58 |     // Check for empty state
  59 |     const emptyState = await page.locator('text=No patients found').count()
  60 |     console.log('Empty state elements:', emptyState)
  61 |     // Check for table
  62 |     const tableCount = await page.locator('table').count()
  63 |     console.log('Table elements:', tableCount)
  64 |     // Check the entire card content
  65 |     const cardContent = await page.locator('.card').first().textContent().catch(() => 'NO CARD')
  66 |     console.log('Card content:', cardContent)
  67 |     // Wait a bit more for React to render
  68 |     await page.waitForTimeout(2000)
> 69 |     await page.waitForSelector('a[href="/patients/new"]', { state: 'visible', timeout: 10000 })
     |                ^ TimeoutError: page.waitForSelector: Timeout 10000ms exceeded.
  70 |     await page.click('a[href="/patients/new"]')
  71 |     await page.waitForURL('**/patients/new')
  72 |     await expect(page.locator('h1.page-title')).toContainText('New Patient')
  73 | 
  74 |     // 6. Fill patient form
  75 |     await page.fill('input[id="firstName"]', 'John')
  76 |     await page.fill('input[id="lastName"]', 'Doe')
  77 |     await page.selectOption('select[id="gender"]', 'MALE')
  78 |     await page.fill('input[id="dateOfBirth"]', '1990-01-15')
  79 |     await page.fill('input[id="phone"]', '9876543210')
  80 |     await page.fill('input[id="email"]', 'john.doe@example.com')
  81 |     await page.fill('textarea[id="address"]', '123 Main St, City, State 12345')
  82 | 
  83 |     // 7. Submit form
  84 |     await page.click('button[type="submit"]:has-text("Create Patient")')
  85 | 
  86 |     // 8. Wait for redirect back to patients list
  87 |     await page.waitForURL('**/patients')
  88 | 
  89 |     // 9. Verify patient appears in list
  90 |     await expect(page.locator('table')).toContainText('John Doe')
  91 |     await expect(page.locator('table')).toContainText('PHY-') // Patient UID format
  92 |     await expect(page.locator('table')).toContainText('MALE')
  93 |     await expect(page.locator('table')).toContainText('9876543210')
  94 | 
  95 |     console.log('✅ E2E test passed: Patient created and appears in list')
  96 |   })
  97 | })
```
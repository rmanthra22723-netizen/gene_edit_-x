# GitHub Actions Setup Guide

## ✅ Successfully Configured CI/CD Workflows

Your GeneEditX project now has comprehensive automated testing and validation through GitHub Actions!

## 📋 What Was Added

### 1. **Validation Workflow** (`validation.yml`)
- HTML5 validation
- CSS validation with Stylelint
- JavaScript validation with ESLint
- File structure verification
- Asset presence checks

### 2. **Unit Tests Workflow** (`unit-tests.yml`)
- Jest test framework with multi-version Node.js testing (18.x, 20.x)
- Comprehensive unit tests for core functions
- Code coverage reporting (70% threshold)
- Coverage upload to Codecov
- Test summary generation

### 3. **Security Scanning Workflow** (`security-scan.yml`)
- NPM dependency audit
- CodeQL static analysis
- Snyk security scanning
- Secret scanning with TruffleHog
- JavaScript security linting
- File permission checks
- SAST with Semgrep
- **Runs weekly on Sundays at 2 AM UTC**

### 4. **Code Quality Workflow** (`code-quality.yml`)
- ESLint linting
- Prettier formatting check
- Code complexity analysis
- Duplicate code detection
- Code metrics (CLOC)
- Best practices validation

### 5. **Accessibility Workflow** (`accessibility.yml`)
- Pa11y accessibility testing
- Lighthouse accessibility audit
- Axe Core accessibility scanning
- HTML CodeSniffer validation
- Alt text validation
- ARIA labels check
- Color contrast analysis

### 6. **Performance Workflow** (`performance.yml`)
- Lighthouse CI with performance scoring
- Web Vitals measurement
- Bundle size analysis
- Load time testing with Puppeteer
- Image optimization check
- **Runs weekly on Sundays at 3 AM UTC**

### 7. **CI/CD Pipeline** (`ci-cd.yml`)
- Orchestrates all workflows
- Provides overall status summary
- Fails if any critical check fails
- Generates comprehensive pipeline report

## 🗂️ New Files Created

```
.github/
└── workflows/
    ├── README.md              # Documentation for workflows
    ├── validation.yml         # Code validation
    ├── unit-tests.yml         # Unit testing
    ├── security-scan.yml      # Security scanning
    ├── code-quality.yml       # Code quality checks
    ├── accessibility.yml      # Accessibility testing
    ├── performance.yml        # Performance testing
    └── ci-cd.yml             # Main CI/CD pipeline

tests/
├── setup.js                   # Jest configuration
└── app.test.js               # Unit tests

package.json                   # Node.js dependencies
.eslintrc.json                # ESLint configuration
.prettierrc.json              # Prettier configuration
babel.config.json             # Babel configuration
```

## 🚀 How to View Workflows

1. Go to your GitHub repository: https://github.com/rmanthra22723-netizen/gene_edit_-x
2. Click on the **Actions** tab
3. You'll see all workflows listed on the left sidebar
4. Click on any workflow to view its runs and results

## 🔄 Workflow Triggers

### Automatic Triggers
- **Push to main/develop branches**: All workflows run
- **Pull requests to main/develop**: All workflows run
- **Weekly schedule**:
  - Security scanning: Sundays at 2 AM UTC
  - Performance testing: Sundays at 3 AM UTC

### Manual Triggers
You can also manually trigger workflows:
1. Go to Actions tab
2. Select the workflow
3. Click "Run workflow" button
4. Choose the branch and click "Run workflow"

## 📊 Viewing Results

### Workflow Status Badges
Add these badges to your README.md for quick status checks:

```markdown
![Validation](https://github.com/rmanthra22723-netizen/gene_edit_-x/actions/workflows/validation.yml/badge.svg)
![Unit Tests](https://github.com/rmanthra22723-netizen/gene_edit_-x/actions/workflows/unit-tests.yml/badge.svg)
![Security](https://github.com/rmanthra22723-netizen/gene_edit_-x/actions/workflows/security-scan.yml/badge.svg)
![Code Quality](https://github.com/rmanthra22723-netizen/gene_edit_-x/actions/workflows/code-quality.yml/badge.svg)
![Accessibility](https://github.com/rmanthra22723-netizen/gene_edit_-x/actions/workflows/accessibility.yml/badge.svg)
![Performance](https://github.com/rmanthra22723-netizen/gene_edit_-x/actions/workflows/performance.yml/badge.svg)
```

### Artifacts
Workflows generate downloadable artifacts:
- Coverage reports (30-day retention)
- Security audit reports (30-day retention)
- Lighthouse reports (30-day retention)
- Duplicate code reports (30-day retention)

To download artifacts:
1. Go to a workflow run
2. Scroll to the "Artifacts" section
3. Click on the artifact name to download

## 🔧 Local Testing

To run tests locally before pushing:

```bash
# Install dependencies
npm install

# Run unit tests
npm test

# Run tests with coverage
npm run test:coverage

# Run linting
npm run lint

# Run all validations
npm run validate
```

## 🔍 Test Coverage

The unit tests cover:
- `cleanSequence()` - DNA sequence cleaning
- `detectSequence()` - Pattern detection for genetic disorders
- `getResult()` - Result generation for detected variants
- Data integrity checks for disorders array
- Sequence examples validation
- Color code validation

Current coverage threshold: **70%** for branches, functions, lines, and statements.

## ⚙️ Optional Configuration

### Enable Snyk Security Scanning
1. Sign up at https://snyk.io/
2. Get your API token
3. Go to GitHub repository Settings → Secrets and variables → Actions
4. Add a new secret: `SNYK_TOKEN`
5. Paste your Snyk API token

### Enable Lighthouse CI Integration
1. Set up Lighthouse CI server or use temporary public storage
2. Go to GitHub repository Settings → Secrets and variables → Actions
3. Add a new secret: `LHCI_GITHUB_APP_TOKEN`
4. Paste your Lighthouse CI token

### Enable Codecov Integration
1. Sign up at https://codecov.io/
2. Connect your GitHub repository
3. Codecov will automatically detect coverage reports

## 🐛 Troubleshooting

### Workflow fails to start
- Check that workflow files are in `.github/workflows/`
- Verify YAML syntax is correct
- Ensure branch names match trigger conditions

### Tests fail locally but pass in CI
- Check Node.js version compatibility
- Verify all dependencies are installed
- Check for environment-specific issues

### Security scans report vulnerabilities
- Review the security scan job logs
- Update dependencies if needed
- Assess severity and impact

### Accessibility tests fail
- Review accessibility job logs
- Check alt text and ARIA labels
- Verify color contrast ratios

### Performance scores are low
- Review Lighthouse report
- Optimize images and assets
- Minimize JavaScript and CSS

## 📈 Workflow Summary

When you push code or create a pull request, the following happens automatically:

1. **Validation** runs first to check code structure
2. **Unit Tests** verify functionality
3. **Security Scan** checks for vulnerabilities
4. **Code Quality** ensures best practices
5. **Accessibility** validates WCAG compliance
6. **Performance** measures load times and optimization
7. **CI/CD Pipeline** summarizes all results

If any critical check fails, the pipeline will fail and you'll need to fix the issues before merging.

## 🎯 Next Steps

1. **Monitor the first run**: Check the Actions tab to see the workflows running
2. **Review results**: Look at the summary and individual job results
3. **Fix any issues**: Address any failing checks
4. **Add badges**: Add workflow status badges to your README.md
5. **Configure optional secrets**: Set up Snyk and Lighthouse CI if desired

## 📚 Documentation

Detailed documentation for each workflow is available in:
- `.github/workflows/README.md`

## 🆘 Support

For issues with GitHub Actions:
1. Check the Actions tab in your repository
2. Review individual workflow logs
3. Check GitHub Actions documentation: https://docs.github.com/en/actions
4. Open an issue in your repository if needed

---

**Your GeneEditX project is now fully automated with comprehensive CI/CD! 🎉**

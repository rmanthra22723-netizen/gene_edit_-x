# GitHub Actions Workflows

This directory contains automated CI/CD workflows for the GeneEditX project.

## Workflows Overview

### 1. Validation (`validation.yml`)
**Purpose**: Validates code structure and syntax
- HTML validation using HTML5 Validator
- CSS validation using Stylelint
- JavaScript validation using ESLint
- File structure verification
- Asset presence check

**Triggers**: Push to main/develop, Pull Requests

### 2. Unit Tests (`unit-tests.yml`)
**Purpose**: Runs automated unit tests
- Jest test framework
- Multi-version Node.js testing (18.x, 20.x)
- Code coverage reporting
- Coverage upload to Codecov
- Test summary generation

**Triggers**: Push to main/develop, Pull Requests

### 3. Security Scanning (`security-scan.yml`)
**Purpose**: Identifies security vulnerabilities
- NPM dependency audit
- CodeQL static analysis
- Snyk security scanning
- Secret scanning with TruffleHog
- JavaScript security linting
- File permission checks
- SAST with Semgrep

**Triggers**: Push to main/develop, Pull Requests, Weekly schedule (Sundays 2 AM UTC)

### 4. Code Quality (`code-quality.yml`)
**Purpose**: Ensures code quality and best practices
- ESLint linting
- Prettier formatting check
- Code complexity analysis
- Duplicate code detection (jscpd)
- Code metrics (CLOC)
- Best practices validation

**Triggers**: Push to main/develop, Pull Requests

### 5. Accessibility (`accessibility.yml`)
**Purpose**: Validates accessibility compliance
- Pa11y accessibility testing
- Lighthouse accessibility audit
- Axe Core accessibility scanning
- HTML CodeSniffer validation
- Alt text validation
- ARIA labels check
- Color contrast analysis

**Triggers**: Push to main/develop, Pull Requests

### 6. Performance (`performance.yml`)
**Purpose**: Measures and optimizes performance
- Lighthouse CI with performance scoring
- Web Vitals measurement
- Bundle size analysis
- Load time testing with Puppeteer
- Image optimization check

**Triggers**: Push to main/develop, Pull Requests, Weekly schedule (Sundays 3 AM UTC)

### 7. CI/CD Pipeline (`ci-cd.yml`)
**Purpose**: Orchestrates all workflows
- Runs all workflows in sequence
- Provides overall status summary
- Fails if any critical check fails
- Generates comprehensive pipeline report

**Triggers**: Push to main/develop, Pull Requests

## Required Secrets

Some workflows require GitHub secrets to be configured:

### Optional Secrets
- `SNYK_TOKEN`: For Snyk security scanning
- `LHCI_GITHUB_APP_TOKEN`: For Lighthouse CI integration

## Test Files

Unit tests are located in the `tests/` directory:
- `tests/setup.js` - Jest configuration
- `tests/app.test.js` - Comprehensive unit tests for app.js

## Coverage Thresholds

The project maintains the following coverage thresholds:
- Branches: 70%
- Functions: 70%
- Lines: 70%
- Statements: 70%

## Artifacts

Workflows generate the following artifacts:
- Coverage reports (30-day retention)
- Security audit reports (30-day retention)
- Lighthouse reports (30-day retention)
- Duplicate code reports (30-day retention)

## Status Badges

Add these badges to your README.md:

```markdown
![Validation](https://github.com/rmanthra22723-netizen/gene_edit_-x/actions/workflows/validation.yml/badge.svg)
![Unit Tests](https://github.com/rmanthra22723-netizen/gene_edit_-x/actions/workflows/unit-tests.yml/badge.svg)
![Security](https://github.com/rmanthra22723-netizen/gene_edit_-x/actions/workflows/security-scan.yml/badge.svg)
![Code Quality](https://github.com/rmanthra22723-netizen/gene_edit_-x/actions/workflows/code-quality.yml/badge.svg)
![Accessibility](https://github.com/rmanthra22723-netizen/gene_edit_-x/actions/workflows/accessibility.yml/badge.svg)
![Performance](https://github.com/rmanthra22723-netizen/gene_edit_-x/actions/workflows/performance.yml/badge.svg)
```

## Local Testing

To run tests locally:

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

## Troubleshooting

### Workflow fails to start
- Check that the workflow files are in `.github/workflows/`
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

## Contributing

When adding new features:
1. Write unit tests for new functionality
2. Ensure all existing tests pass
3. Run local validation before pushing
4. Review CI/CD results after push
5. Address any failing checks

## Support

For issues with GitHub Actions workflows:
1. Check the Actions tab in the repository
2. Review individual workflow logs
3. Check GitHub Actions documentation
4. Open an issue if needed

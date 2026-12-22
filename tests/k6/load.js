import http from 'k6/http';
import { check } from 'k6';
import exec from 'k6/execution';

const BASE_URL = __ENV.BASE_URL || 'http://127.0.0.1:8000';
const TOTAL_ITERATIONS = 100;
const CASES_PER_ITERATION = 3;

http.setResponseCallback(http.expectedStatuses(200, 401));

export const options = {
  scenarios: {
    api_load_cases: {
      executor: 'shared-iterations',
      vus: 10,
      iterations: TOTAL_ITERATIONS,
      maxDuration: '2m',
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<1000'],
  },
};

export default function () {
  const iteration = exec.scenario.iterationInTest;
  const cases = [
    {
      suffix: 'HEALTH',
      path: '/api/health',
      expectedStatus: 200,
    },
    {
      suffix: 'REFERENCE',
      path: `/api/disorders?q=${iteration % 5}`,
      expectedStatus: 200,
    },
    {
      suffix: 'AUTH_GUARD',
      path: '/api/overview',
      expectedStatus: 401,
    },
  ];

  for (const testCase of cases) {
    const caseId = `TC-K6-${testCase.suffix}-${String(iteration).padStart(3, '0')}`;
    const response = http.get(`${BASE_URL}${testCase.path}`, {
      tags: { test_case_id: caseId },
      timeout: '10s',
    });
    check(response, {
      [`${caseId}: expected HTTP ${testCase.expectedStatus}`]: (res) =>
        res.status === testCase.expectedStatus,
    });
  }
}

export function handleSummary(data) {
  const checkValues = data.metrics.checks?.values || {};
  const iterationCount = data.metrics.iterations?.values?.count || 0;
  const summary = {
    suite: 'Helix local API k6 load test',
    planned_test_cases: TOTAL_ITERATIONS * CASES_PER_ITERATION,
    executed_iterations: iterationCount,
    executed_test_cases: iterationCount * CASES_PER_ITERATION,
    checks_passed: checkValues.passes || 0,
    checks_failed: checkValues.fails || 0,
    metrics: {
      http_requests: data.metrics.http_reqs?.values?.count || 0,
      request_failure_rate: data.metrics.http_req_failed?.values?.rate || 0,
      request_duration_ms: data.metrics.http_req_duration?.values || {},
    },
  };
  return {
    'reports/k6-summary.json': JSON.stringify(summary, null, 2),
    stdout: `${JSON.stringify(summary, null, 2)}\n`,
  };
}
import http from 'k6/http';
import { check, sleep } from 'k6';

// 50 concurrent virtual users for 30 seconds
export const options = {
  vus: 50,
  duration: '30s',
  thresholds: {
    // 95% of requests must finish within 500ms
    http_req_duration: ['p(95)<500'],
    // Error rate must be less than 1%
    http_req_failed: ['rate<0.01'],
  },
};

const BASE_URL = 'http://localhost:5173';

export default function () {
  // Load the main index.html
  const res = http.get(BASE_URL);

  check(res, {
    'is status 200': (r) => r.status === 200,
    'body contains road-watch': (r) => r.body.includes('road-watch'),
  });

  // Small delay to simulate user reading the page
  sleep(1);
}

import http from 'k6/http';
import { check, sleep } from 'k6';

// Simulating Firebase REST API calls to test Firestore Client resilience
// Using the Firebase REST API endpoint to query reports
const FIREBASE_PROJECT_ID = 'your-firebase-project-id'; // Replace with actual ID
const FIRESTORE_URL = `https://firestore.googleapis.com/v1/projects/${FIREBASE_PROJECT_ID}/databases/(default)/documents/reports`;

export const options = {
  stages: [
    { duration: '10s', target: 20 },  // Ramp up to 20 users
    { duration: '30s', target: 20 },  // Stay at 20 users
    { duration: '10s', target: 0 },   // Ramp down
  ],
  thresholds: {
    http_req_duration: ['p(95)<2000'], // Firebase can be slower, giving it 2s threshold
    http_req_failed: ['rate<0.05'],    // Max 5% error rate
  },
};

export default function () {
  // If FIREBASE_PROJECT_ID is default, just mock the request locally for demonstration
  if (FIREBASE_PROJECT_ID === 'your-firebase-project-id') {
    const res = http.get('http://localhost:5173');
    check(res, { 'mock passed': (r) => r.status === 200 });
    sleep(1);
    return;
  }

  const res = http.get(FIRESTORE_URL);
  
  check(res, {
    'status is 200': (r) => r.status === 200,
  });

  sleep(Math.random() * 2); // Random sleep between 0-2 seconds
}

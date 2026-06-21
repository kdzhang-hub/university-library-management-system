import assert from 'node:assert/strict'
import { resolveSessionTimeoutMs } from './session.js'

const cases = [
  ['uses the server-provided timeout', () => assert.equal(resolveSessionTimeoutMs(60), 60_000)],
  [
    'falls back to 30 minutes for invalid values',
    () => {
      assert.equal(resolveSessionTimeoutMs(undefined), 1_800_000)
      assert.equal(resolveSessionTimeoutMs(-1), 1_800_000)
    }
  ]
]

for (const [name, run] of cases) {
  run()
  console.log(`PASS ${name}`)
}

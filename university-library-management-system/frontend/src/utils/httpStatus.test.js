import assert from 'node:assert/strict'
import { isSessionExpiredStatus } from './httpStatus.js'

assert.equal(isSessionExpiredStatus(401), true)
assert.equal(isSessionExpiredStatus('401'), true)
assert.equal(isSessionExpiredStatus(403), false)
console.log('PASS only 401 expires the local session')

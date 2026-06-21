import assert from 'node:assert/strict'
import { isStrongPassword } from './password.js'

const cases = [
  [
    'accepts documented demo passwords',
    () => {
      assert.equal(isStrongPassword('Admin@123456'), true)
      assert.equal(isStrongPassword('Library@1234'), true)
      assert.equal(isStrongPassword('Reader@123456'), true)
    }
  ],
  ['rejects short passwords', () => assert.equal(isStrongPassword('Aa@123'), false)],
  [
    'requires upper, lower, number and special characters',
    () => {
      assert.equal(isStrongPassword('abcdefghijkl'), false)
      assert.equal(isStrongPassword('ABCDEFGHIJK1!'), false)
      assert.equal(isStrongPassword('Abcdefghijkl!'), false)
      assert.equal(isStrongPassword('Abcdefghijkl1'), false)
    }
  ]
]

for (const [name, run] of cases) {
  run()
  console.log(`PASS ${name}`)
}

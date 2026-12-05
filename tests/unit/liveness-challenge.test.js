import test from 'node:test'
import assert from 'node:assert/strict'
import { FlashSampler } from '../../frontend/src/liveness/flash-challenge.js'
import { appendLivenessChallenge, requestLivenessChallenge } from '../../frontend/src/liveness/liveness-api.js'

const sampleRGB = {
  baseline: { r: 100, g: 100, b: 100 },
  red: { r: 135, g: 102, b: 96 },
  blue: { r: 95, g: 101, b: 132 },
}

function driveSequence(flash, order) {
  for (const ms of [0, 50, 100]) flash.add(sampleRGB.baseline, ms, ms / 1000)
  let t = 160
  flash.phase(t)
  const stages = order === 'BR' ? ['blue', 'red'] : ['red', 'blue']
  for (const stage of stages) {
    flash.present(stage, t + 10, (t + 10) / 1000)
    for (const dt of [170, 260, 520]) {
      flash.add(sampleRGB[stage], t + dt, (t + dt) / 1000)
    }
    t += 550
    flash.phase(t)
  }
  flash.present('off', t + 10, (t + 10) / 1000)
  flash.phase(t + 250)
  return flash.result()
}

test('FlashSampler supports randomized BR and RB orders and records observedOrder', () => {
  const rb = driveSequence(new FlashSampler(0, { flashOrder: 'RB' }), 'RB')
  assert.equal(rb.flashOrder, 'RB')
  assert.equal(rb.observedOrder, 'RB')
  assert.equal(rb.passed, true)

  const br = driveSequence(new FlashSampler(0, { flashOrder: 'BR' }), 'BR')
  assert.equal(br.flashOrder, 'BR')
  assert.equal(br.observedOrder, 'BR')
  assert.equal(br.passed, true)

  // Spoofing RB sequence when server requested BR must fail
  const spoof = driveSequence(new FlashSampler(0, { flashOrder: 'BR' }), 'RB')
  assert.equal(spoof.passed, false)
})

test('requestLivenessChallenge and appendLivenessChallenge bind server challenge to FormData', async () => {
  const issued = {
    challenge_id: '11111111-2222-4333-8444-555555555555',
    flash_order: 'BR',
    expires_at: '2026-12-01T10:00:00Z',
    signature: 'abc-sig',
  }
  let calledUrl = ''
  const ch = await requestLivenessChallenge({
    fetcher: async url => {
      calledUrl = url
      return Response.json(issued, { status: 201 })
    },
  })
  assert.equal(calledUrl, '/api/v1/liveness/challenge')
  assert.equal(ch.flash_order, 'BR')

  const form = new FormData()
  appendLivenessChallenge(form, { ...ch, observed_order: 'BR' })
  assert.equal(form.get('liveness_challenge_id'), issued.challenge_id)
  assert.equal(form.get('liveness_flash_order'), 'BR')
  assert.equal(form.get('liveness_signature'), 'abc-sig')
  assert.equal(form.get('liveness_observed_order'), 'BR')
})

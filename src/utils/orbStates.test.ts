import test from 'node:test';
import assert from 'node:assert/strict';
import { getOrbStateConfig, ORB_STATES } from './orbStates';

test('ORB_STATES defines all six required JARVIS assistant states uniquely', () => {
  const ids = ORB_STATES.map((s) => s.id);
  assert.deepEqual(ids, ['idle', 'listening', 'thinking', 'speaking', 'processing', 'error']);
  assert.equal(new Set(ids).size, 6);
});

test('getOrbStateConfig returns matching config and waveform activation only for voice states', () => {
  assert.equal(getOrbStateConfig('listening').showWaveform, true);
  assert.equal(getOrbStateConfig('speaking').showWaveform, true);
  assert.equal(getOrbStateConfig('idle').showWaveform, false);
  assert.equal(getOrbStateConfig('thinking').showWaveform, false);
  assert.equal(getOrbStateConfig('processing').showWaveform, false);
  assert.equal(getOrbStateConfig('error').showWaveform, false);
  assert.ok(getOrbStateConfig('thinking').orbitMs < getOrbStateConfig('idle').orbitMs);
});

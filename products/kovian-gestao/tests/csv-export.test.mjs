import test from 'node:test';
import assert from 'node:assert/strict';
import { escapeCsvCell } from '../src/csv-export.js';

test('quotes CSV values and escapes embedded quotes', () => {
  assert.equal(escapeCsvCell('Ana; "Ruan"'), '"Ana; ""Ruan"""');
});

test('neutralizes formula-like values', () => {
  assert.equal(escapeCsvCell('=1+1'), '"\'=1+1"');
  assert.equal(escapeCsvCell('  @SUM(A1:A2)'), '"\'  @SUM(A1:A2)"');
  assert.equal(escapeCsvCell('-SUM(A1:A2)'), '"\'-SUM(A1:A2)"');
});

test('preserves negative numeric values', () => {
  assert.equal(escapeCsvCell('-125.50'), '"-125.50"');
  assert.equal(escapeCsvCell('-0,75'), '"-0,75"');
});

test('handles nullish values and line-leading control characters', () => {
  assert.equal(escapeCsvCell(null), '""');
  assert.equal(escapeCsvCell('\t=1+1'), '"\'\t=1+1"');
});

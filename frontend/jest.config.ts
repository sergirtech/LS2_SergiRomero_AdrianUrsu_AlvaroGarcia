import { createDefaultPreset } from 'ts-jest';

const tsJestTransformCfg = createDefaultPreset().transform;

/** @type {import("jest").Config} **/
export default {
  preset: 'ts-jest',
  setupFilesAfterEnv: ['<rootDir>/jest.setup.ts'],
  testEnvironment: 'jest-environment-jsdom',
  transform: {
    ...tsJestTransformCfg,
  },
  moduleNameMapper: {
    '\\.svg$': '<rootDir>/src/utils/__mocks__/svg.ts',
  },
  collectCoverage: true,
  // Measure every source file, not only the ones a test imports, so an untested file lowers the figure.
  collectCoverageFrom: [
    'src/**/*.{ts,tsx}',
    '!src/**/__tests__/**',
    '!src/**/__mocks__/**',
    '!src/testUtils/**',
    '!src/**/*.d.ts',
  ],
  coverageReporters: ['json', 'html', 'text-summary'],
  // README asks for more than 90% test coverage.
  coverageThreshold: {
    global: {
      branches: 90,
      functions: 90,
      lines: 90,
      statements: 90,
    },
  },
};

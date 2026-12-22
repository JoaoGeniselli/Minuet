import { defineConfig } from 'vitest/config'

export default defineConfig({
  test: {
    // Integration tests need the Firebase emulators and run with `npm run test:emu`.
    exclude: process.env.EMULATORS ? ['node_modules/**'] : ['node_modules/**', '**/*.emulator.test.ts'],
    include: process.env.EMULATORS ? ['**/*.emulator.test.ts'] : ['src/**/*.test.{ts,tsx}'],
  },
})

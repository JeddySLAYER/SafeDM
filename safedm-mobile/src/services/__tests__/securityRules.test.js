/* eslint-env jest */
import {
  DEFAULT_SECURITY_FLAGS,
  getStoredSecurityRules,
  isSecurityFlagEnabled,
} from "../securityRules";

const mockStorage = new Map();

jest.mock("@react-native-async-storage/async-storage", () => ({
  getItem: jest.fn(async (key) => mockStorage.get(key) || null),
  setItem: jest.fn(async (key, value) => mockStorage.set(key, value)),
}));

describe("security rules", () => {
  beforeEach(() => mockStorage.clear());

  test("uses safe defaults when no manifest is cached", async () => {
    await expect(getStoredSecurityRules()).resolves.toEqual({
      version: null,
      flags: DEFAULT_SECURITY_FLAGS,
      officialApps: [],
      knownFileHashes: [],
    });
  });

  test("normalizes cached flags and keeps unknown flags out", async () => {
    mockStorage.set("safedm_security_rules", JSON.stringify({
      version: "rules-1.0.1",
      feature_flags: { url_analysis: false, unknown: true },
    }));
    await expect(getStoredSecurityRules()).resolves.toEqual({
      version: "rules-1.0.1",
      flags: { ...DEFAULT_SECURITY_FLAGS, url_analysis: false },
      officialApps: [],
      knownFileHashes: [],
    });
  });

  test("requires an explicit true value", () => {
    expect(isSecurityFlagEnabled({ url_analysis: true }, "url_analysis")).toBe(true);
    expect(isSecurityFlagEnabled({ url_analysis: "true" }, "url_analysis")).toBe(false);
  });
});

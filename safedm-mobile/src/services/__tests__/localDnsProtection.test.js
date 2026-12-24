/* eslint-env jest */
import { evaluateDnsHostname } from "../localDnsProtection";

describe("evaluateDnsHostname", () => {
  test("blocks an exact or subdomain match", () => {
    expect(evaluateDnsHostname("login.bad.test", { dns: ["bad.test"] }).status).toBe("BLOCK");
  });

  test("does not block a lookalike suffix", () => {
    expect(evaluateDnsHostname("bad.test.example", { dns: ["bad.test"] }).status).toBe("ALLOW");
  });

  test("normalizes protocol and trailing dot", () => {
    expect(evaluateDnsHostname("https://BAD.TEST./path", { dns: ["bad.test"] }).hostname).toBe("bad.test");
  });
});

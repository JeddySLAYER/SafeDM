/* eslint-env jest */
import { classifyQrPayload } from "../qrPayload";

describe("classifyQrPayload", () => {
  test("routes QR links to URL analysis", () => {
    expect(classifyQrPayload("https://example.com/login")).toEqual({
      type: "url",
      value: "https://example.com/login",
      url: "https://example.com/login",
    });
  });

  test("recognizes non-link QR payloads without executing them", () => {
    expect(classifyQrPayload("WIFI:T:WPA;S:Home;P:secret;;").type).toBe("wifi");
    expect(classifyQrPayload("hello SafeDM").type).toBe("text");
  });
});

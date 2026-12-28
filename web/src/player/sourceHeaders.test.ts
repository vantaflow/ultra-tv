import { describe, expect, it } from "vitest";
import { addSourceHeaders, mpegtsConfig } from "./engine";

// #368 : User-Agent et Referer de la source perdus par hls.js et mpegts.js, le fournisseur recevait celui de repli (VLC).
describe("en-têtes de la source transmis aux lecteurs", () => {
  const headers = { "X-UT-UA": "IPTVSmartersPro", "X-UT-Referer": "http://exemple.invalid/" };

  it("hls.js : ajoutés au contexte de la requête, sans perdre ceux déjà présents", () => {
    const context: { headers?: Record<string, string> } = { headers: { Range: "bytes=0-1" } };
    addSourceHeaders(context, headers);
    expect(context.headers).toEqual({ Range: "bytes=0-1", ...headers });
  });

  it("hls.js : source sans réglage, contexte inchangé (aucune requête de contrôle CORS en plus)", () => {
    const context: { headers?: Record<string, string> } = {};
    addSourceHeaders(context, {});
    expect(context.headers).toBeUndefined();
  });

  it("mpegts.js : lus dans la configuration", () => {
    expect(mpegtsConfig({ live: true }, headers).headers).toEqual(headers);
    expect(mpegtsConfig({ live: true }).headers).toEqual({});
  });
});

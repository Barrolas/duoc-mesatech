const { createProxyMiddleware } = require("http-proxy-middleware");

const gateway = "https://v2khybjs2j.execute-api.us-east-1.amazonaws.com";

function proxyApi() {
  return createProxyMiddleware({
    target: gateway,
    changeOrigin: true,
    onProxyReq(proxyReq) {
      // El navegador manda Origin en el POST. El BFF lo trata como CORS
      // y responde 403 "Invalid CORS request" aunque el origen sea el mismo.
      proxyReq.removeHeader("origin");
      proxyReq.removeHeader("referer");
    },
  });
}

module.exports = function (app) {
  app.use("/api", proxyApi());
  app.use("/v1", proxyApi());
  app.use("/v2", proxyApi());
};

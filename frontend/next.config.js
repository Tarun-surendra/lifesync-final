/** @type {import('next').NextConfig} */
const nextConfig = {
  reactStrictMode: true,

  // enable standalone build for Docker
  output: "standalone",

  // ignore TS errors so build doesn't stop
  typescript: {
    ignoreBuildErrors: true,
  },

  async rewrites() {
    return [
      {
        source: "/api/:path*",
        destination: `${process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080"}/api/:path*`,
      },
    ];
  },
};

module.exports = nextConfig;
const backendUrl = process.env.BACKEND_URL || 'http://localhost:8080';

module.exports = {
  '/internet-speed': {
    target: backendUrl,
    secure: false,
    changeOrigin: true,
  },
};

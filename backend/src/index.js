import config from './config.js';
import logger from './utils/logger.js';
import { createServer } from './server.js';

function start() {
  const server = createServer();
  server.listen(config.PORT, () => {
    logger.info(`Backend server listening on port ${config.PORT}`);
  });

  server.on('error', (error) => {
    logger.error('Server error', { error: error?.message });
    process.exitCode = 1;
  });
}

start();

function formatMessage(level, message, context) {
  const timestamp = new Date().toISOString();
  if (context && Object.keys(context).length > 0) {
    return `[${timestamp}] ${level.toUpperCase()}: ${message} ${JSON.stringify(context)}`;
  }

  return `[${timestamp}] ${level.toUpperCase()}: ${message}`;
}

const logger = {
  info(message, context = undefined) {
    console.log(formatMessage('info', message, context));
  },
  error(message, context = undefined) {
    console.error(formatMessage('error', message, context));
  }
};

export default logger;

// 8R Hi Timer — Zepp OS Mini Program entry
import { log as Logger } from '@zos/utils'
import { ensureDefaults } from './lib/storage'

const logger = Logger.getLogger('8r-hi-timer')

App({
  globalData: {},
  onCreate() {
    try {
      ensureDefaults()
    } catch (e) {
      logger.error('storage init failed: ' + e)
    }
    logger.log('app onCreate')
  },
  onDestroy() {
    logger.log('app onDestroy')
  },
})

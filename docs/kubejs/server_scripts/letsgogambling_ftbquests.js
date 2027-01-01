// Let's Go Gambling! + FTB Quests through KubeJS and FTB XMod Compat (the supported scripting path): a Custom task counted from
// casino wins, and a Custom reward paid through the casino's books. The ids are the example chapter's
// (docs/kubejs/ftbquests/chapters/high_roller.snbt -> <instance>/config/ftbquests/quests/chapters/). Copy this file to
// <instance>/kubejs/server_scripts/. Without FTB Quests and FTB XMod Compat it does nothing.
//
// The native task type letsgogambling:casino (rounds won, dollars wagered, a multiplier, keys earned) needs no script at all;
// this is for anything else a pack wants to count.

const LUCKY_TASK = '4852000000000201'   // "Lucky streak": win 3 rounds
const LUCKY_REWARD = '4852000000000301' // its reward: $25

if (Platform.isLoaded('ftbquests') && Platform.isLoaded('ftbxmodcompat')) {
  // a Custom task's target comes from the script (the quest book keeps none)
  FTBQuestsEvents.customTask(LUCKY_TASK, e => {
    e.setMaxProgress(3)
    console.info(`[hr-example] ftbquests custom task ${LUCKY_TASK}: win 3 rounds`)
  })

  // only rounds the boards count: never a casino owner's own bets at their casino, never a tournament's virtual chips
  LetsGoGamblingEvents.win(e => {
    if (e.player && e.event.result().counted()) {
      const data = FTBQuests.getServerDataFromPlayer(e.player)
      data.addProgress(LUCKY_TASK, 1)
      console.info(`[hr-example] ftbquests progress ${e.player.username} ${LUCKY_TASK} -> ${data.getTaskProgress(LUCKY_TASK)}`)
    }
  })

  // money made by a quest goes through the books with its reason, within scripts.maxDollarsPerDay (0 by default: refused)
  FTBQuestsEvents.customReward(LUCKY_REWARD, e => {
    const ok = LetsGoGambling.credit(e.player, 25, 'ftbq_lucky_streak')
    console.info(`[hr-example] ftbquests reward ${e.player.username}: ${ok ? '$25' : 'refused (' + LetsGoGambling.refusal() + ')'}`)
    if (!ok) {
      e.player.tell(Text.yellow('This server does not pay dollars for quests (scripts.maxDollarsPerDay).'))
    }
  })

  // every quest object completed (a task, a quest, a chapter), the native casino tasks' included: they need no script, this
  // only says so in the log
  FTBQuestsEvents.completed(e => {
    console.info(`[hr-example] ftbquests completed ${e.getObject()} ${e.getObject().getTitle().getString()}`)
  })

  console.info('[hr-example] ftbquests script loaded')
}

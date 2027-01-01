// Let's Go Gambling! + KubeJS: the LetsGoGambling binding (safe calls through the casino's books), behind an operator command
// /hrdemo <what> [args], each call's result logged with "[hr-example]". Copy to <instance>/kubejs/server_scripts/.
//
//   /hrdemo api                          the API version and the games
//   /hrdemo balance                      your balance (dollars)
//   /hrdemo credit <dollars>             creates dollars: refused unless scripts.maxDollarsPerDay allows (0 by default)
//   /hrdemo debit <dollars>              takes dollars to the house (scripts.allowDebit; never during a break or self-exclusion)
//   /hrdemo keys <n>                     Crate Keys: refused unless scripts.maxKeysPerDay allows (0 by default)
//   /hrdemo top <board> [game]           a leaderboard: top_winners, biggest_win, most_played, net_profit, tournament
//   /hrdemo tournament <game> [rules]    a tournament registering for 1 minute ("fee=5 minutes=10 payout=top3")
//   /hrdemo start [number]               starts a registering tournament now (the last one created here by default)
//
// Every refused call returns false (0, an empty list) and LetsGoGambling.refusal() says why.
// (KubeJS's Rhino: a Java string's split() takes no JS regex, hence String(...); one function per subcommand keeps each
// const in its own scope, which Rhino needs inside a switch.)

const said = (e, text) => {
  console.info(`[hr-example] ${text}`)
  e.respond(Text.of(text))
}

const result = (ok) => ok ? 'ok' : `refused (${LetsGoGambling.refusal()})`
let lastTournament = 0

const demo = {
  api: (e, a) => said(e, `api ${LetsGoGambling.apiVersion()} games ${LetsGoGambling.games().size()}`),
  balance: (e, a) => said(e, `balance ${e.player.username} ${LetsGoGambling.balance(e.player)}`),
  credit: (e, a) => said(e, `credit ${a[1]} -> ${result(LetsGoGambling.credit(e.player, Number(a[1]), 'hrdemo'))} balance ${LetsGoGambling.balance(e.player)}`),
  debit: (e, a) => said(e, `debit ${a[1]} -> ${result(LetsGoGambling.debit(e.player, Number(a[1]), 'hrdemo'))} balance ${LetsGoGambling.balance(e.player)}`),
  keys: (e, a) => said(e, `keys ${a[1]} -> ${result(LetsGoGambling.grantKeys(e.player, Number(a[1]), 'hrdemo'))}`),
  top: (e, a) => {
    const rows = LetsGoGambling.leaderboard(a[1], a[2] || '', 5)
    let line = `top ${a[1]} ${a[2] || 'all'} rows=${rows.size()}`
    rows.forEach(r => { line += ` ${r.get('name')}=${r.get('value')}` })
    said(e, rows.size() || !LetsGoGambling.refusal() ? line : `${line} refused (${LetsGoGambling.refusal()})`)
  },
  tournament: (e, a) => {
    const created = LetsGoGambling.createTournament(a[1], a.slice(2).join(' '), 1)
    if (created > 0) lastTournament = created
    said(e, `tournament ${a[1]} -> ${created > 0 ? '#' + created : result(false)}`)
  },
  start: (e, a) => {
    const number = a[1] ? Number(a[1]) : lastTournament
    said(e, `start #${number} -> ${result(LetsGoGambling.startTournament(number))}`)
  }
}

ServerEvents.basicCommand('hrdemo', e => {
  const args = String(e.input || '').trim().split(/\s+/)
  const run = demo[args[0]]
  if (run) {
    run(e, args)
  } else {
    said(e, 'hrdemo: api | balance | credit <dollars> | debit <dollars> | keys <n> | top <board> [game] | tournament <game> [rules] | start [n]')
  }
})

console.info('[hr-example] commands script loaded: /hrdemo')

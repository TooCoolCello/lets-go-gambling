// Let's Go Gambling! + KubeJS: every casino event (the LetsGoGamblingEvents group), logged with "[hr-example]";
// a big win, a jackpot and an arm wrestle won announced to the server. Copy to <instance>/kubejs/server_scripts/. Guide: docs/kubejs/README.md.
//
// Each handler gets: e.event (the Game API event: call its accessors, e.event.game(), e.event.result().multiplier()),
// e.player (the online player it concerns, or null), e.playerId (their UUID, or null) and e.server.
// Amounts in the events are cents (100 = $1). The events are read-only: the money has moved when they fire.

const dollars = (cents) => '$' + (Number(cents) / 100).toFixed(2)

LetsGoGamblingEvents.roundStart(e => {
  console.info(`[hr-example] roundStart ${e.event.game()} round=${e.event.round()} tournament=${e.event.tournament()}`)
})

LetsGoGamblingEvents.betPlaced(e => {
  console.info(`[hr-example] betPlaced ${e.event.name()} ${dollars(e.event.amount())} at ${e.event.game()} (${e.event.reason()})`)
})

LetsGoGamblingEvents.win(e => {
  const r = e.event.result()
  console.info(`[hr-example] win ${r.name()} staked ${dollars(r.wagered())} got ${dollars(r.returned())} x${r.multiplier().toFixed(2)} at ${e.event.game()} counted=${r.counted()}`)
  // "won an arm wrestle": the winner's win at an arm_wrestle table (a draw gives both stakes back, so it is no win); an
  // onlooker whose bet in the spectators' pool won has a win there too, with spectator() true
  if (e.event.game() === 'arm_wrestle' && !r.spectator()) {
    e.server.tell(Text.yellow(`${r.name()} won an arm wrestle and ${dollars(r.returned())}`))
  }
})

LetsGoGamblingEvents.bigWin(e => {
  const r = e.event.result()
  console.info(`[hr-example] bigWin ${r.name()} x${r.multiplier().toFixed(1)} at ${e.event.game()}`)
  if (r.counted()) {
    e.server.tell(Text.gold(`${r.name()} just won ${r.multiplier().toFixed(1)}x their stake at ${e.event.game()}!`))
  }
})

LetsGoGamblingEvents.jackpot(e => {
  console.info(`[hr-example] jackpot ${e.player ? e.player.username : e.event.player()} ${dollars(e.event.amount())} at ${e.event.game()}`)
  e.server.tell(Text.gold(`JACKPOT! ${dollars(e.event.amount())} at ${e.event.game()}`))
})

LetsGoGamblingEvents.roundEnd(e => {
  const results = e.event.results()
  let line = `[hr-example] roundEnd ${e.event.game()} round=${e.event.round()} results=${results.size()}`
  results.forEach(r => { line += ` ${r.name()}:${dollars(r.wagered())}->${dollars(r.returned())}` })
  console.info(line)
})

LetsGoGamblingEvents.keyDrop(e => {
  console.info(`[hr-example] keyDrop ${e.event.name()} source=${e.event.source()} pity=${e.event.pity()}`)
})

LetsGoGamblingEvents.crateOpen(e => {
  console.info(`[hr-example] crateOpen ${e.event.name()} ${e.event.crate()} tier=${e.event.tier()} prize=${e.event.prize().getHoverName().getString()}`)
})

LetsGoGamblingEvents.tournamentStart(e => {
  console.info(`[hr-example] tournamentStart #${e.event.number()} ${e.event.game()} entrants=${e.event.entrants()} pool=${dollars(e.event.pool())}`)
})

LetsGoGamblingEvents.tournamentResult(e => {
  console.info(`[hr-example] tournamentResult #${e.event.number()} ${e.event.name()} place=${e.event.place()} prize=${dollars(e.event.prize())} stack=${dollars(e.event.stack())}`)
})

LetsGoGamblingEvents.tournamentEnd(e => {
  console.info(`[hr-example] tournamentEnd #${e.event.number()} cancelled=${e.event.cancelled()} reason=${e.event.reason()}`)
})

LetsGoGamblingEvents.questComplete(e => {
  console.info(`[hr-example] questComplete ${e.event.name()} ${e.event.quest()} (${e.event.period()}) chips=${dollars(e.event.chips())} keys=${e.event.keys()}`)
})

// Every line of the books (bets, payouts, gifts, shop, rewards...): a busy server writes many, so this one logs only the
// larger movements and every server script's own
LetsGoGamblingEvents.transaction(e => {
  const t = e.event
  if (t.player() && (t.reason().startsWith('script_') || Math.abs(Number(t.delta())) >= 10000)) {
    console.info(`[hr-example] transaction #${t.tx()} ${t.name()} ${dollars(t.delta())} balance=${dollars(t.balance())} ${t.reason()}`)
  }
})

console.info(`[hr-example] events script loaded (Let's Go Gambling! API ${LetsGoGambling.apiVersion()})`)

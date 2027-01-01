// Let's Go Gambling! + KubeJS: big wins and jackpots for a Discord channel. Copy to
// <instance>/kubejs/server_scripts/. Guide: docs/kubejs/README.md, "Big wins on Discord".
//
// KubeJS lets no script open a network connection (its class filter denies java.net), and Let's Go Gambling! has no network or
// Discord code of its own. So this script writes each announcement to a small outbox file, and discord_relay.py (next to
// this folder in docs/kubejs), run beside the server, posts the new ones to a Discord webhook. Nothing else is needed:
// without the relay the file just keeps the latest announcements.

const OUTBOX = 'kubejs/data/letsgogambling_discord.json' // in the instance folder; the relay reads it
const MIN_WIN = 1000 // dollars won beyond the stake: a smaller big win is not posted (the server's big-win rule comes first)
const KEEP = 50 // announcements the outbox keeps for the relay

// "$12,500.00" from cents (100 = $1)
const money = (cents) => {
  const c = Math.round(Number(cents))
  const whole = String(Math.floor(c / 100)).replace(/\B(?=(\d{3})+(?!\d))/g, ',')
  return '$' + whole + '.' + String(c % 100).padStart(2, '0')
}
// "strider racing" from "strider_racing": the server may not have the casino's game names in its language
const gameName = (id) => String(id).replace(/_/g, ' ')
// a player's name, its underscores not taken for Discord's italics
const who = (name) => String(name).replace(/_/g, '\\_')

let outbox = []
let lastId = 0
let lastJackpot = { player: '', at: 0 } // a jackpot's spin is a big win too: one post, the jackpot's

function post(text) {
  let id = Date.now()
  if (id <= lastId) {
    id = lastId + 1 // ids only grow, across restarts too: the relay posts each id once
  }
  lastId = id
  outbox.push({ id: id, text: text })
  if (outbox.length > KEEP) {
    outbox.shift()
  }
  JsonIO.write(OUTBOX, { items: outbox })
  console.info(`[hr-discord] queued #${id}: ${text}`)
}

// A big win (the server's rule, config winCards.*) of at least MIN_WIN; never a tournament's virtual chips or play the
// public boards leave out (a casino owner's own bets at their casino). The amount is what they won beyond their stake,
// after any winnings tax.
LetsGoGamblingEvents.bigWin(e => {
  const r = e.event.result()
  const net = Number(r.returned()) - Number(r.wagered())
  if (!r.counted() || e.event.tournament() != null || net < MIN_WIN * 100
      || (String(r.player()) === lastJackpot.player && Date.now() - lastJackpot.at < 5000)) {
    return
  }
  post(`:moneybag: **${who(r.name())}** won **${money(net)}** at ${gameName(e.event.game())}` + (r.spectator() ? ' (backing a fighter)' : ''))
})

LetsGoGamblingEvents.jackpot(e => {
  if (e.event.tournament() != null) {
    return
  }
  const name = e.player ? e.player.username : String(e.event.player())
  lastJackpot = { player: String(e.event.player()), at: Date.now() }
  post(`:rotating_light: **JACKPOT!** **${who(name)}** won **${money(e.event.amount())}** at ${gameName(e.event.game())}`)
})

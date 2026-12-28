# Coin Flip
Heads or tails: one coin a round decides every bet. A two-seat table from the **Coin Flip** add-on, the Game API's sample (a separate mod).

{{preview coinflip:coin_flip_table}}
{{facts coinflip:coin_flip_table}}

## Playing
- Pick **Heads** or **Tails** just above the bottom bar (or with A and D), set the amount in the Bet control and press **Bet** (or E). You may back both sides.
- **Flip** (Space) tosses the coin once everyone seated has pressed it; with nothing down it places the shown bet first. The coin goes up, turns over and lands in the brass tray: the side that lands up wins.
- A winning bet returns 1.98 times its stake; the other side's bets are lost. The **Last flips** panel lists the recent coins, newest first.

## Provably fair
The coin is drawn from the round's seed, whose hash is shown top left before betting closes. Once the coin has landed the seed is shown and the flip is replayed from it, with the check mark when it matches. [Provably fair](page:start/fair).

## House edge
1%: each side wins half the time and returns 1.98 times the stake, so 99% of what is bet comes back on average.

## Getting one
The add-on is a sample for developers: the table has no recipe and is not in a creative tab. An operator can `/give @s coinflip:coin_flip_table`.

# Security

## Report a weakness

Report it in private with [this form](https://github.com/osrs-clansocket/clansocket-plugin/security/advisories/new). Only you and the maintainers can read the report. A ticket on the [Discord server](https://discord.gg/RQ9H9naf7E) is a private thread and works as well. Please open no public issue for it.

State the plugin version, how to repeat it and what an attacker gains. Leave out the data of other players.

## What counts

- data that leaves the client while its switch is off
- events that reach a service nobody approved
- a consent prompt that shows something other than what the player approves
- text from the relay or a service that acts in the client
- a signed key that works after its end, or for another clan or player

A test that floods the live service harms its users. Run the relay on your own computer for it. The README of [clansocket.relay](https://github.com/osrs-clansocket/clansocket.relay) shows how.

## Versions

A fix is made for the newest version on the Plugin Hub alone.

The [privacy statement](https://clansocket.com/#privacy) says which data passes the relay and what is stored.

# ChestLock

ChestLock is a Minecraft Paper plugin allowing players to lock their chests, furnaces, or other containers.

This project is very much a work-in-progress. Please don't use it on a real server!

## How to Use

Requires a permissions manager plugin such as LuckPerms or GroupManager.

### Commands For End Users

|Command|Description|Permission|
|-|-|-|
|`/lock`|Puts a lock on the container the player is looking at. Also works on double chests. |`chestlock.lock`|
|`/lock remove`|Removes a lock on the container the player is looking at. Must be the owner,<br/>whitelisted, a friend of the owner, or have a special permission:<br/>`chestlock.lock.remove.others`|`chestlock.lock`|
|`/lock auto`|Toggle auto-lock mode, which will automatically apply locks to any placed<br/>containers.|`chestlock.lock.auto`|
|`/lock friend <player>`|Adds to the player's friend list. A player's friends can automatically access<br/>any of their containers.|`chestlock.friend`|
|`/lock unfriend <player>`|Removes from the player's friend list.|`chestlock.friend`|

### Commands and Permissions For Admins

|Command|Description|Permission|
|-|-|-|
|`/lock friend <player> <target>`|Adds a player (`player`) to another player's (`target`) friend list.|`chestlock.friend.others`|
|`/lock unfriend <player> <target>`|Removes a player (`player`) from another player's (`target`) friend list.|`chestlock.friend.others`|
|`/chestlock reload`|Reloads all translation files in `plugins/ChestLock/lang`.|`chestlock.command.reload`|
|`/chestlock version`|Returns version information about the plugin.|`chestlock.command.version`|
|-|Allows a player to bypass any container lock restrictions.|`chestlock.bypass`|

## License

This project is licensed under the MIT License, a copy of which can be found at `LICENSE.txt`.
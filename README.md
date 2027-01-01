![Centurião](capa-centuriao-animado.gif)

[Português](README.pt-BR.md)

# Centurião

A small device with a screen (ESP32-C3) that senses movement in a room through the Wi-Fi signal and warns you.

## What it does

- **Presence warning:** when the Wi-Fi signal fluctuates, the screen turns red.
- **Estimates distance** and whether there are 1, 2, or 3 or more people. It is a guess, not a count.
- **Sends the status to your web page** when it changes and every 10 seconds.

## Screens (change every 15 seconds)

1. City, date, time, weather, dollar, euro and bitcoin.
2. Numbers of the day: minutes, seconds, day of the year and days left.
3. Radar: presence, distance and people.
4. Location: approximate city, latitude, longitude and altitude.

## Buttons

- With the red warning on screen, the first press closes it for 1 minute.
- One button locks or unlocks the screen rotation. The other goes to the next screen.

## What it does not do

- It does not show who the person is or where they are in the room.
- It does not find out who is using your Wi-Fi.
- It may not notice a person standing still.

## License

MIT. See `LICENSE`.

# Home semplice per proiettore WiMiUS (Google TV)

Una schermata iniziale leggera con sole sei app: Netflix, Disney+, Prime Video,
HBO Max, RaiPlay e MUBI. In basso ci sono "Impostazioni" e "Altre app".
Non ha pubblicità, non usa Internet e non lascia servizi in background.

## Prima di iniziare

Sul Mac, installa `adb` (serve [Homebrew](https://brew.sh)):

```bash
brew install --cask android-platform-tools
```

Sul proiettore, **dentro Google TV** (non nel menu blu con "iOS Cast"):

1. Impostazioni → Sistema → Informazioni → premi 7 volte su "Build sistema operativo Android TV".
2. Impostazioni → Sistema → Opzioni sviluppatore → attiva "Debug USB" o "Debug wireless".
3. Prendi nota dell'indirizzo IP in Impostazioni → Rete e Internet → la tua rete.

Le voci possono avere nomi un po' diversi.

## Uso

Mac e proiettore devono essere sulla stessa rete Wi-Fi. Dal Terminale, in questa cartella:

| Comando | Cosa fa |
|---|---|
| `./proiettore.sh collega` | Collega il Mac al proiettore |
| `./proiettore.sh info` | Legge modello, memoria e app installate e le salva in `info.txt`. Non modifica nulla |
| `./proiettore.sh installa` | Installa la nuova schermata e la apre. Quella originale resta attiva |
| `./proiettore.sh home` | Fa aprire la nuova schermata al tasto Home |
| `./proiettore.sh ripristina` | Toglie la nuova schermata e riattiva l'originale |

`home` può chiedere di disattivare la schermata iniziale di Google TV. Se poi il
tasto Home non funziona, lo script la riattiva da solo.

Finito tutto, disattiva il debug nelle Opzioni sviluppatore. Riattivalo se vuoi ripristinare.

## Ricompilare l'app

`app/build.sh`, su Ubuntu/Debian. La chiave di firma non è nel repository: con una
chiave diversa, esegui `./proiettore.sh ripristina` prima di reinstallare.

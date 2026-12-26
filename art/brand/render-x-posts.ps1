# Renders the blueprint images for the X posts (art/brand/x-posts) with headless Edge. Needs a wiki build.
$ErrorActionPreference = 'Continue'
$edge = 'C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe'
$dir = $PSScriptRoot
$base = 'file:///' + $dir.Replace([char]92,[char]47) + '/'
function Shot($page, $query, $out) {
  & $edge --headless=new --disable-gpu --hide-scrollbars --allow-file-access-from-files --virtual-time-budget=3000 '--window-size=1600,900' "--screenshot=$dir\x-posts\$out" ($base + $page + '?' + $query) 2>$null | Out-Null
}
$e = [uri]::EscapeDataString
Shot 'x-card.html' 'key=aoi&no=25&name=Aoi&el=flash&home=Taiga' '01-aoi.png'
Shot 'x-scheme.html' ("mode=ruins&el=aurora&fig=" + $e.Invoke('Fig. 02 &#183; <b>Ancient ruins</b>') + "&kicker=" + $e.Invoke('New in 0.9.0-beta') + "&title=" + $e.Invoke('Ancient|ruins') + "&sub=" + $e.Invoke('Broken pillars crowned by the|<b>three elements</b>, an altar and|a <b>chest buried</b> beneath it.')) '02-ruins.png'
Shot 'x-scheme.html' ("mode=lineup&fig=" + $e.Invoke('Fig. 03 &#183; <b>0.9.0-beta line-up</b>') + "&kicker=" + $e.Invoke('Happy New Year') + "&title=" + $e.Invoke('Hello,|2027') + "&sub=" + $e.Invoke('<b>15 Spectrobes</b> with their own|designs arrive in 0.9.0-beta.')) '03-lineup.png'
Shot 'x-card.html' 'key=zoza&no=34&name=Zoza&el=corona&home=Desert' '04-zoza.png'
Shot 'x-scheme.html' ("mode=crater&fig=" + $e.Invoke('Fig. 05 &#183; <b>Meteor crater</b>') + "&kicker=" + $e.Invoke('New in 0.9.0-beta') + "&title=" + $e.Invoke('Meteor|craters') + "&sub=" + $e.Invoke('A scorched bowl around an|<b>obsidian core</b>, fossils of all|three elements and a <b>wreck</b>.')) '05-crater.png'
Shot 'x-scheme.html' ("mode=discord&fig=" + $e.Invoke('Fig. 06 &#183; <b>Community</b>') + "&kicker=" + $e.Invoke('Community') + "&title=" + $e.Invoke('Join the|Discord') + "&sub=" + $e.Invoke('Be the first to try updates,|share what you dig up and|<b>help shape the mod</b>.')) '06-discord.png'
Shot 'x-card.html' 'key=nagu&no=13&name=Nagu&el=flash&home=Frozen%20river' '07-nagu.png'
Shot 'x-scheme.html' ("mode=hover&fig=" + $e.Invoke('Fig. 08 &#183; <b>Low flight</b>') + "&kicker=" + $e.Invoke('New in 0.9.0-beta') + "&title=" + $e.Invoke('Some fly,|some float') + "&sub=" + $e.Invoke('Hovering companions keep a low|height, <b>rise before steps</b> and|<b>land before they scan</b>.')) '08-flying.png'
Shot 'x-scheme.html' ("mode=shot&img=" + $e.Invoke('x-posts/09-gallery-site.png') + "&kicker=" + $e.Invoke('On the website') + "&title=" + $e.Invoke('Blueprint|gallery') + "&sub=" + $e.Invoke('Slide from <b>sketch to model</b>,|switch colours and check each|Spectrobe&#39;s <b>size in blocks</b>.')) '09-gallery.png'
Shot 'x-card.html' 'key=kubaku&no=49&name=Kubaku&el=aurora&home=Meadow' '10-kubaku.png'
Shot 'x-scheme.html' ("mode=lineup&fig=" + $e.Invoke('Fig. 11 &#183; <b>Together Update</b>') + "&kicker=" + $e.Invoke('Merry Christmas') + "&title=" + $e.Invoke('0.9.0-beta|is here') + "&sub=" + $e.Invoke('Our gift to you: trade, dig|and explore <b>together</b>. On CurseForge,|GitHub and <b>soon on Modrinth</b>.')) '11-release.png'

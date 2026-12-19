"""Original geometric Raavan crest rendered once at build time."""
import cairosvg, math, random
def banner():
    r=random.Random(108)
    parts=['''<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" viewBox="0 0 960 360" width="960" height="360">
    <defs>
    <radialGradient id="blood"><stop stop-color="#e71208"/><stop offset=".53" stop-color="#58070b"/><stop offset="1" stop-color="#080709"/></radialGradient>
    <linearGradient id="metal" x2=".2" y2="1"><stop stop-color="#fff0a0"/><stop offset=".32" stop-color="#e6a048"/><stop offset=".7" stop-color="#822413"/><stop offset="1" stop-color="#ffc472"/></linearGradient>
    <linearGradient id="shade"><stop stop-color="#080709"/><stop offset="1" stop-color="#080709" stop-opacity="0"/></linearGradient>
    <g id="half" stroke-linejoin="round">
    <path fill="#0a0609" stroke="url(#metal)" stroke-width="2" d="M0 0L27 55 53 27 57 77 105 38 83 118 102 109 83 169 114 146 92 207 75 210 65 248 0 303Z"/>
    <path fill="url(#metal)" d="M0 5L23 66 15 86 0 75 M26 75L49 43 45 85 82 66 63 103 29 89 70 112 20 98Z M0 94L75 121 78 133 0 110Z M0 119L62 138 19 130 0 157Z"/>
    <path fill="#951515" d="M0 25L12 62 0 51 M5 171L32 154 77 144 61 160 27 178Z M76 175L66 204 22 225 37 195Z"/>
    <path fill="#ff331c" d="M11 171L76 145 52 173 28 178Z"/>
    <path fill="#fff3bf" d="M17 171L65 154 49 168 31 173Z"/>
    <path fill="url(#metal)" d="M10 160L30 137 83 136 42 143Z M8 180L23 206 0 196Z M80 174L52 190 29 212 63 196Z M92 186L101 170 94 192 80 206Z M0 221Q9 200 43 212Q85 231 104 203Q93 249 48 234Q7 213 0 228Z M0 237L34 243 15 250 0 246Z M56 242L28 276 0 292 23 265Z"/>
    <path fill="#ea3818" d="M0 253L18 259 0 283Z M0 82L12 99 0 117Z"/>
    <circle cx="84" cy="207" r="11" fill="none" stroke="#ec9c42" stroke-width="3"/>
    </g><g id="mask"><use xlink:href="#half"/><use xlink:href="#half" transform="scale(-1 1)"/></g>
    </defs>
    <rect width="960" height="360" fill="#080709"/><ellipse cx="705" cy="176" rx="380" ry="282" fill="url(#blood)"/>''']
    for radius in (144,151,176,198,245):
        parts.append(f'<circle cx="705" cy="180" r="{radius}" stroke="#da4322" stroke-width="1.6" opacity=".64" fill="none"/>')
    for i in range(120):
        parts.append(f'<path transform="translate(705 180) rotate({3*i})" d="M0 -155V-{174 if i%5==0 else 163}" stroke="#ffab61" opacity=".75" stroke-width="2"/>')
    for x,y,k in [(0,0,.29),(-213,100,.42),(213,100,.42),(-167,68,.55),(167,68,.55),(-123,49,.68),(123,49,.68),(-77,29,.78),(77,29,.78),(0,13,1.1)]:
        parts.append(f'<use xlink:href="#mask" transform="translate({705+x} {y}) rotate({x/7}) scale({k})" opacity="{1 if k>1 else .65}"/>')
    for i in range(140):
        parts.append(f'<path d="M{r.randrange(330,960)} {r.randrange(360)}l3 -{r.randrange(2,10)}" stroke="#ff502a" opacity="{r.random():.2f}" stroke-width="2"/>')
    parts.append('<rect width="515" height="360" fill="url(#shade)"/></svg>')
    return cairosvg.svg2png(bytestring=''.join(parts).encode())

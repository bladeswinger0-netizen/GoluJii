"""Inline the web app into one HTML file (demo preview): python3 tools/build_preview.py OUT.html"""
import base64, pathlib, sys
www = pathlib.Path(__file__).resolve().parent.parent / 'app/src/main/assets/www'
read = lambda p: (www / p).read_text(encoding='utf-8')
markup = read('index.html').split('<!--APP-->')[1].split('<!--/APP-->')[0]
names = ('shorts-zero', 'data', 'art', 'store', 'api', 'app')
scripts = ''.join(f'<script>\n{read("js/" + n + ".js")}</script>\n' for n in names)
font = 'data:font/woff;base64,' + base64.b64encode((www / 'fonts/dmsans.woff').read_bytes()).decode()
css = read('styles.css').replace('fonts/dmsans.woff', font)
out = f'<title>AY+ VidPlay</title>\n<style>\n{css}</style>\n{markup}<script>window.PREVIEW = true;</script>\n{scripts}'
pathlib.Path(sys.argv[1]).write_text(out, encoding='utf-8')

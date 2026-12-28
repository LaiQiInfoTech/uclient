import { mkdirSync, readFileSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import type { SiteConfig, UserConfig } from 'vitepress'
import { docGroups, guideGroups } from './services.mts'

const origin = 'https://docs.userver.laiqi.club'
const pages = docGroups.flatMap(group => group.items.map(item => item.key + '.md'))

function markdown(srcDir: string, file: string) {
  const content = readFileSync(join(srcDir, file), 'utf8')
    .replaceAll('\r\n', '\n')
    .replace(/^---\n[\s\S]*?\n---\n/, '')
  return content.split(/(^```[^\n]*\n[\s\S]*?^```[ \t]*$)/gm).map((block, index) => {
    if (index % 2) return block.replace(/^(```\w+) \[[^\n]+\]/, '$1')
    return block
      .replace(/^:::(?: code-group)?\n/gm, '')
      .replace(/^(#{1,6} .+) \{#[\w-]+\}$/gm, '$1')
      .replace(/\]\(([/#][^\s)]*)\)/g, (_, href: string) => {
        const link = new URL(href, origin + '/' + file)
        if (link.pathname === '/') link.pathname = '/index'
        if (link.hash) link.pathname = link.pathname.replace(/\.md$/, '') + '.html'
        else if (!link.pathname.includes('.')) link.pathname += '.md'
        return '](' + link.href + ')'
      })
  }).join('').trim()
}

function documents(srcDir: string) {
  const files = new Map(pages.map(file => [file, markdown(srcDir, file)]))
  const groups = docGroups.map(group => {
    const links = group.items.map(item => '- [' + item.text + '](' + origin + '/' + item.key + '.md) ' + item.task)
    return '## ' + group.text + '\n\n' + links.join('\n')
  })
  const intro = files.get('index.md')!
  const summary = intro.split('\n\n')[1]
  const directory = groups.slice(guideGroups.length).join('\n\n')
  files.set('services.md', files.get('services.md') + '\n\n' + directory)
  files.set('index.md', intro + '\n\n[按用途查找服务](' + origin + '/services.md)')
  files.set('llms-full.txt', Array.from(files, ([file, body]) =>
    '来源 ' + origin + '/' + file + '\n\n' + body
  ).join('\n\n---\n\n'))
  files.set('llms.txt', [
    '# Userver', '> ' + summary, ...groups, '## Optional\n\n- [完整文档](' + origin + '/llms-full.txt)',
  ].join('\n\n'))
  return files
}

export function agentFiles({ srcDir, outDir }: SiteConfig) {
  for (const [file, content] of documents(srcDir)) {
    const path = join(outDir, file)
    mkdirSync(dirname(path), { recursive: true })
    writeFileSync(path, content + '\n')
  }
}

export const agentFilesDev: UserConfig['vite'] = {
  plugins: [{
    name: 'userver-agent-docs',
    configureServer(server) {
      server.middlewares.use((req, res, next) => {
        const file = req.url?.slice(1)
        if (!file || !(pages.includes(file) || file === 'llms.txt' || file === 'llms-full.txt')) return next()
        res.setHeader('Content-Type', (file.endsWith('.md') ? 'text/markdown' : 'text/plain') + '; charset=utf-8')
        res.end(documents(server.config.root).get(file) + '\n')
      })
    },
  }],
}

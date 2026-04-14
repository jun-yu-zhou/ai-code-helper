import { marked } from 'marked'
import hljs from 'highlight.js/lib/core'
import java from 'highlight.js/lib/languages/java'
import javascript from 'highlight.js/lib/languages/javascript'
import xml from 'highlight.js/lib/languages/xml'
import bash from 'highlight.js/lib/languages/bash'
import json from 'highlight.js/lib/languages/json'
import yaml from 'highlight.js/lib/languages/yaml'
import sql from 'highlight.js/lib/languages/sql'
import python from 'highlight.js/lib/languages/python'
import markdown from 'highlight.js/lib/languages/markdown'
import 'highlight.js/styles/github-dark.css'

hljs.registerLanguage('java', java)
hljs.registerLanguage('javascript', javascript)
hljs.registerLanguage('js', javascript)
hljs.registerLanguage('xml', xml)
hljs.registerLanguage('html', xml)
hljs.registerLanguage('bash', bash)
hljs.registerLanguage('shell', bash)
hljs.registerLanguage('json', json)
hljs.registerLanguage('yaml', yaml)
hljs.registerLanguage('yml', yaml)
hljs.registerLanguage('sql', sql)
hljs.registerLanguage('python', python)
hljs.registerLanguage('py', python)
hljs.registerLanguage('markdown', markdown)
hljs.registerLanguage('md', markdown)

marked.setOptions({
  gfm: true,
  breaks: true
})

marked.use({
  renderer: {
    code(token) {
      const rawCode = token?.text ?? ''
      const lang = (token?.lang || '').trim().toLowerCase()
      const validLang = lang && hljs.getLanguage(lang) ? lang : ''
      const highlighted = validLang
        ? hljs.highlight(rawCode, { language: validLang }).value
        : hljs.highlightAuto(rawCode).value
      const langClass = validLang ? ` language-${validLang}` : ''
      return `<pre><code class="hljs${langClass}">${highlighted}</code></pre>`
    }
  }
})

function normalizeMarkdownText(text) {
  if (typeof text !== 'string') return ''

  let normalized = text
    .replace(/\uFEFF/g, '')
    .replace(/\r\n/g, '\n')
    .replace(/\r/g, '\n')

  // Some model responses contain literal "\n" instead of real newlines.
  if (normalized.includes('\\n') && !normalized.includes('\n')) {
    normalized = normalized.replace(/\\n/g, '\n')
  }

  // If code fences are unbalanced during streaming/final output, close once for stable render.
  const fenceMatches = normalized.match(/```/g)
  if (fenceMatches && fenceMatches.length % 2 !== 0) {
    normalized += '\n```'
  }

  return normalized
}

function escapeHtml(text) {
  return text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
}

export function renderMarkdown(text) {
  const normalized = normalizeMarkdownText(text)
  if (!normalized) return ''

  try {
    return marked.parse(normalized)
  } catch (error) {
    return escapeHtml(normalized).replace(/\n/g, '<br>')
  }
}

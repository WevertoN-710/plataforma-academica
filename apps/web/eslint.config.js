import js from '@eslint/js'
import globals from 'globals'
import reactHooks from 'eslint-plugin-react-hooks'
import reactRefresh from 'eslint-plugin-react-refresh'
import tseslint from 'typescript-eslint'
import { defineConfig, globalIgnores } from 'eslint/config'

// Armazenamento no navegador é proibido para token, senha e dado pessoal. Sem caso de uso
// legítimo hoje, a regra proíbe qualquer uso; quem precisar abre a discussão.
const ARMAZENAMENTO_PROIBIDO =
  'Não guarde dados no navegador: a sessão vive no cookie HttpOnly (regras de segurança no cliente).'

export default defineConfig([
  globalIgnores(['dist']),
  {
    files: ['**/*.{ts,tsx}'],
    extends: [
      js.configs.recommended,
      tseslint.configs.recommended,
      reactHooks.configs.flat.recommended,
      reactRefresh.configs.vite,
    ],
    languageOptions: {
      globals: globals.browser,
    },
    rules: {
      // Texto vindo da API é sempre exibido como texto.
      'no-restricted-syntax': [
        'error',
        {
          selector: "JSXAttribute[name.name='dangerouslySetInnerHTML']",
          message: 'Proibido dangerouslySetInnerHTML: exiba o conteúdo como texto.',
        },
        {
          selector: "Property[key.name='dangerouslySetInnerHTML']",
          message: 'Proibido dangerouslySetInnerHTML: exiba o conteúdo como texto.',
        },
      ],
      'no-restricted-globals': [
        'error',
        { name: 'localStorage', message: ARMAZENAMENTO_PROIBIDO },
        { name: 'sessionStorage', message: ARMAZENAMENTO_PROIBIDO },
        { name: 'indexedDB', message: ARMAZENAMENTO_PROIBIDO },
      ],
      'no-restricted-properties': [
        'error',
        { object: 'window', property: 'localStorage', message: ARMAZENAMENTO_PROIBIDO },
        { object: 'window', property: 'sessionStorage', message: ARMAZENAMENTO_PROIBIDO },
        { object: 'window', property: 'indexedDB', message: ARMAZENAMENTO_PROIBIDO },
      ],
    },
  },
])

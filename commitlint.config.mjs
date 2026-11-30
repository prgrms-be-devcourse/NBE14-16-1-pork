const commitlintConfig = {
	extends: ['@commitlint/config-conventional'],
	parserPreset: {
		parserOpts: {
			headerPattern: /^(?:\[([A-Z][A-Z0-9]+-\d+)\]\s?)?(\w+): (.+)$/,
			headerCorrespondence: ['ticket', 'type', 'subject'],
		},
	},
	plugins: [
		{
			rules: {
				'ticket-empty': ({ ticket }) => [
					Boolean(ticket),
					'제목 앞에 Jira 티켓을 붙여 주세요. 예) [PORK-12]feat: 제목',
				],
			},
		},
	],
	rules: {
		'ticket-empty': [2, 'always'],
		'type-enum': [
			2,
			'always',
			['feat', 'fix', 'refactor', 'style', 'docs', 'test', 'chore', 'build'],
		],
		'scope-empty': [2, 'always'],
		'subject-max-length': [2, 'always', 50],
		'subject-case': [0],
		'header-max-length': [2, 'always', 80],
		'body-max-line-length': [0],
		'footer-max-line-length': [0],
	},
};

export default commitlintConfig;

const fs = require('node:fs');

const event = JSON.parse(fs.readFileSync(process.env.GITHUB_EVENT_PATH, 'utf8'));
const body = event.pull_request.body || '';
const sections = ['Summary', 'Evidence', 'Merge Danger'];
const withoutComments = body.replace(/<!--[\s\S]*?-->/g, '');
const headings = [...withoutComments.matchAll(/^##[ \t]+(.+?)[ \t]*$/gm)];

for (const section of sections) {
    const index = headings.findIndex((heading) => heading[1] === section);
    if (index === -1) {
        console.error(`필수 항목이 없습니다: ${section}`);
        process.exitCode = 1;
        continue;
    }

    const start = headings[index].index + headings[index][0].length;
    const end = headings[index + 1]?.index ?? withoutComments.length;
    if (!withoutComments.slice(start, end).trim()) {
        console.error(`내용을 작성해 주세요: ${section}`);
        process.exitCode = 1;
    }
}

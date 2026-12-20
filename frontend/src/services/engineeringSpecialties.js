const titles = ['硬装专项', '软装专项', '水电专项', '空调安装专项'];

export function engineeringSpecialtyTitle(title) {
  return ['装修专项', '硬修专项', '硬装专项'].includes(title) ? titles[0] : title;
}

export function compareEngineeringSpecialties(left, right) {
  const rank = (group) => {
    const index = titles.indexOf(engineeringSpecialtyTitle(group.name));
    return index < 0 ? titles.length : index;
  };
  return rank(left) - rank(right);
}

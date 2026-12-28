/* Variant previews use only the existing local creature renders. */
'use strict';
for (const profile of document.querySelectorAll('[data-creature-profile]')) {
  const preview=profile.querySelector('[data-profile-preview]');
  const link=profile.querySelector('[data-preview-link]');
  const caption=profile.querySelector('[data-preview-caption]');
  const buttons=[...profile.querySelectorAll('[data-profile-image]')];
  if(!preview||!link||!caption)continue;
  for(const button of buttons)button.addEventListener('click',()=>{
    preview.src=button.dataset.profileImage;
    link.href=button.dataset.profileImage;
    caption.textContent=button.dataset.variantLabel;
    for(const other of buttons)other.setAttribute('aria-pressed',String(other.dataset.profileImage===button.dataset.profileImage));
  });
  const selected=buttons.find(button=>'#'+button.id===location.hash);
  if(selected)selected.click();
}

// Evolution lines: each card combines a color with a custom part; the render for every pair is bundled.
for (const card of document.querySelectorAll('[data-form-card]')) {
  const image=card.querySelector('[data-form-image]');
  const link=card.querySelector('.card-link');
  const profile=link&&link.getAttribute('href');
  const state={color:'0',part:''};
  for (const button of card.querySelectorAll('button[data-color],button[data-part]')) button.addEventListener('click',()=>{
    const field='color' in button.dataset?'color':'part';
    state[field]=button.dataset[field];
    for (const other of button.parentElement.querySelectorAll('button')) other.setAttribute('aria-pressed',String(other===button));
    image.src=card.dataset.base+state.part+state.color+'.png';
    if(link)link.href=state.color==='0'?profile:profile+'#variant-'+state.color;
  });
}

// Krawl families: pointing at a variant previews it in the family card.
for (const card of document.querySelectorAll('[data-family-card]')) {
  const image=card.querySelector('[data-family-image]');
  const preview=card.querySelector('[data-family-link]');
  const members=[...card.querySelectorAll('[data-family-member]')];
  const show=member=>{
    image.src=member.dataset.image;image.alt=member.dataset.name;preview.href=member.getAttribute('href');
    for (const other of members) other===member?other.setAttribute('aria-current','true'):other.removeAttribute('aria-current');
  };
  for (const member of members){member.addEventListener('pointerenter',()=>show(member));member.addEventListener('focus',()=>show(member));}
  // Krawl with two forms (Swar / Swar Flash): the buttons switch which one the row shows.
  for (const group of card.querySelectorAll('.family-forms')) {
    const link=group.parentElement.querySelector('[data-family-member]');
    for (const button of group.querySelectorAll('button')) button.addEventListener('click',()=>{
      link.href=button.dataset.href;link.dataset.image=button.dataset.image;link.dataset.name=button.dataset.name;
      link.querySelector('img').src=button.dataset.image;link.querySelector('[data-family-name]').textContent=button.dataset.name;
      for (const other of group.querySelectorAll('button')) other.setAttribute('aria-pressed',String(other===button));
      show(link);
    });
  }
}

// A link such as spectrobe-spikan.html#variant-2 opens the profile on that color.
if (/^#variant-\d+$/.test(location.hash)) {
  const button=document.querySelector('[data-form-card] '+location.hash);
  if(button){button.click();addEventListener('load',()=>button.closest('[data-form-card]').scrollIntoView({block:'center'}),{once:true});}
}
